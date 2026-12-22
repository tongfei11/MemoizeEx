package net.wastu.memoize.sync

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.wastu.memoize.data.NoteRepository
import net.wastu.memoize.data.NoteAttachment
import net.wastu.memoize.data.NoteSpace
import java.io.File
import net.wastu.memoize.ui.AppGraph
import net.wastu.memoize.ui.ConnectionService
import net.wastu.memoize.ui.ConnectionSettings
import net.wastu.memoize.ui.SyncStatus
import java.util.concurrent.TimeUnit

/** Foreground and WorkManager use one active account and the same serialized durable sync engine. */
class MemoizeConnectionService(private val graph: AppGraph, private val allowLoopbackForTests: Boolean = false) : ConnectionService {
    private val context: Context = graph.context.applicationContext
    private val accounts = AccountStore(context, allowLoopbackForTests)
    private val ready = CompletableDeferred<Unit>()
    private val activation = Mutex()
    private val settingsFlow = MutableStateFlow(ConnectionSettings())
    private val statusFlow = MutableStateFlow(SyncStatus("正在恢复账号…", busy = true))
    override val settings: StateFlow<ConnectionSettings> = settingsFlow
    override val status: StateFlow<SyncStatus> = statusFlow
    private var engine: SyncEngine? = null
    private var activeApi: MemosApi? = null
    private var syncJob: Job? = null
    private var wakeJob: Job? = null
    private var repeatSync = false
    private var forceRequested = false
    private var currentToken: String? = null
    private var currentServerUri: java.net.URI? = null

    fun authenticatedToken(): String? = currentToken
    fun currentServer(): java.net.URI? = currentServerUri

    init {
        graph.scope.launch {
            try {
                val config = accounts.configuration()
                if (config != null) {
                    val notes = graph.repository.value.forAccount(config.namespace)
                    notes.importLocalDrafts()
                    graph.repository.value = notes
                    settingsFlow.value = ConnectionSettings(config.server, config.user.removePrefix("users/"), connected = true)
                    val credentials = accounts.load()
                    if (credentials != null) {
                        currentToken = credentials.token
                        currentServerUri = java.net.URI.create(config.server)
                        activeApi = MemosClient(config.server, credentials.token, config.user, allowLoopbackForTests)
                        engine = SyncEngine(notes, requireNotNull(activeApi))
                        statusFlow.value = SyncStatus("已保存在本设备", online = false)
                        registerBackgroundWork()
                    } else statusFlow.value = SyncStatus("请在设置中重新连接以恢复同步，笔记仍安全保留在本设备。", needsAuthentication = true, online = false)
                } else statusFlow.value = SyncStatus(online = false)
            } catch (_: Exception) {
                statusFlow.value = SyncStatus("未能恢复账号凭据，请在设置中重新连接；本地笔记仍安全保留。", needsAuthentication = true, online = false)
            } finally { ready.complete(Unit) }
            trigger()
        }
        registerConnectivityObserver()
        graph.scope.launch {
            ready.await()
            graph.repository.collectLatest { notes ->
                var previous: String? = null
                notes.changes.collect {
                    val pending = notes.pending()
                    val cleanup = notes.attachmentCleanup()
                    val fingerprint = pending.joinToString("|") { "${it.noteId}:${it.revision}:${it.kind}:${it.retryAt}" } +
                        cleanup.joinToString("|") { "${it.attachment.id}:${it.deleteAfter}:${it.retryAt}" }
                    if (previous != fingerprint && (pending.isNotEmpty() || cleanup.isNotEmpty())) trigger()
                    previous = fingerprint
                }
            }
        }
        (context as? Application)?.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) { graph.scope.launch { ready.await(); trigger() } }
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    /** Namespace restoration only; it never waits for authentication or network. */
    suspend fun awaitRepository(): NoteRepository {
        ready.await()
        return graph.repository.value
    }

    /** On-demand downloads use current credentials without exposing tokens or cross-account transport. */
    suspend fun downloadAttachment(repository: NoteRepository, attachment: NoteAttachment, destination: File) {
        ready.await()
        activation.withLock {
            require(repository.account == graph.repository.value.account) { "该文件属于其他账号。" }
            val api = activeApi ?: error("请先在设置中连接服务器后再下载文件，已缓存的原始文件可离线查看。")
            try { api.download(attachment, destination) }
            catch (error: MemosApiException) {
                if (error.needsAuthentication) {
                    repository.setMetadata("authenticationPaused", "true")
                    statusFlow.value = SyncStatus("请在设置中重新连接后再下载文件，本地笔记仍保留在本设备。", needsAuthentication = true)
                }
                throw error
            }
        }
    }

    override suspend fun connect(server: String, token: String) {
        ready.await()
        activation.withLock {
            statusFlow.value = SyncStatus("正在连接…", busy = true)
            try {
                val normalized = MemosClient.normalizedServer(server, allowLoopbackForTests).toASCIIString()
                val user = MemosClient(normalized, token, allowLoopbackForTests = allowLoopbackForTests).authenticate()
                val config = AccountConfiguration(normalized, user,
                    MemosClient.accountNamespace(MemosClient.normalizedServer(normalized, allowLoopbackForTests), user))
                syncJob?.cancel(); syncJob?.join(); wakeJob?.cancel()
                val notes = graph.repository.value.forAccount(config.namespace)
                // Only the never-configured local namespace is claimable, and the claim is transactional.
                accounts.save(AccountCredentials(config, token))
                notes.importLocalDrafts()
                graph.repository.value = notes
                currentToken = token
                currentServerUri = java.net.URI.create(normalized)
                activeApi = MemosClient(normalized, token, user, allowLoopbackForTests)
                engine = SyncEngine(notes, requireNotNull(activeApi))
                notes.setMetadata("authenticationPaused", "false")
                notes.setMetadata("retryAt", "")
                notes.retry()
                settingsFlow.value = ConnectionSettings(normalized, user.removePrefix("users/"), connected = true)
                statusFlow.value = SyncStatus("已连接，笔记已保存在本设备", online = true)
                registerBackgroundWork()
                trigger()
            } catch (error: CancellationException) { throw error }
            catch (error: Exception) {
                statusFlow.value = SyncStatus(error.message ?: "连接失败，本地笔记仍安全保留。",
                    needsAuthentication = error is MemosApiException && error.needsAuthentication,
                    online = false)
                throw error
            }
        }
    }

    override suspend fun retry() {
        ready.await()
        graph.repository.value.retry()
        graph.repository.value.setMetadata("retryAt", "")
        trigger(force = true)
    }

    override suspend fun sync(force: Boolean): Boolean {
        ready.await()
        if (engine == null) return true
        trigger(force = force)
        syncJob?.join()
        return true
    }

    override suspend fun refreshSpaces(): List<NoteSpace> {
        ready.await()
        return activation.withLock {
            val api = activeApi ?: error("请先在设置中连接 Memos 服务器。")
            val spaces = api.listSpaces()
            graph.repository.value.replaceSpaces(spaces)
            spaces
        }
    }

    override suspend fun createSpace(title: String, description: String, icon: String): NoteSpace {
        ready.await()
        return activation.withLock {
            val api = activeApi ?: error("请先在设置中连接 Memos 服务器。")
            val created = api.createSpace(title, description, icon)
            graph.repository.value.upsertSpace(created)
            created
        }
    }

    override suspend fun updateSpace(name: String, title: String, description: String, icon: String): NoteSpace {
        ready.await()
        return activation.withLock {
            val api = activeApi ?: error("请先在设置中连接 Memos 服务器。")
            val updated = api.updateSpace(name, title, description, icon)
            graph.repository.value.upsertSpace(updated)
            updated
        }
    }

    suspend fun runBackground(): Boolean {
        ready.await()
        val active = engine ?: return true
        syncJob?.join()
        return synchronize(active, force = false)
    }

    private fun trigger(force: Boolean = false) {
        if (engine == null) return
        forceRequested = forceRequested || force
        wakeJob?.cancel()
        if (syncJob?.isActive == true) { repeatSync = true; return }
        syncJob = graph.scope.launch {
            do {
                repeatSync = false
                val active = engine ?: break
                val requested = forceRequested
                forceRequested = false
                synchronize(active, requested)
            } while (repeatSync)
        }
    }

    private suspend fun synchronize(active: SyncEngine, force: Boolean): Boolean = activation.withLock {
        if (active !== engine) return@withLock true
        val notes = graph.repository.value
        statusFlow.value = statusFlow.value.copy(message = "正在同步…", busy = true)
        var completed = true
        try {
            active.synchronizeOnce(force)
            graph.refreshWidgets?.invoke()
            val paused = notes.metadata("authenticationPaused") == "true"
            val failures = notes.pending().count { it.error != null } + notes.attachmentCleanup().count { it.error != null }
            statusFlow.value = when {
                paused -> SyncStatus("请在设置中重新连接以恢复同步，本地笔记仍保留在本设备。", needsAuthentication = true, online = false)
                failures > 0 -> SyncStatus("有 $failures 项内容需要注意，数据已保存在本设备", online = true)
                notes.pending().isNotEmpty() -> SyncStatus("等待同步", online = true)
                else -> SyncStatus("已是最新", online = true)
            }
        } catch (error: CancellationException) { throw error }
        catch (error: Exception) {
            val auth = error is MemosApiException && error.needsAuthentication
            statusFlow.value = SyncStatus(if (auth) "请在设置中重新连接以恢复同步，本地笔记仍保留在本设备。"
                else error.message ?: "当前处于离线状态，笔记已安全保存在本设备。", needsAuthentication = auth, online = false)
            completed = auth || (error is MemosApiException && !error.retryable)
        }
        val wake = active.nextWake()
        if (wake != null && notes.metadata("authenticationPaused") != "true") {
            val wait = maxOf(0, wake - System.currentTimeMillis())
            wakeJob?.cancel()
            wakeJob = graph.scope.launch { delay(wait); trigger() }
            scheduleBackgroundWork(wait)
        }
        completed
    }

    private fun registerBackgroundWork() {
        val periodic = PeriodicWorkRequestBuilder<MemoizeSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(connectivity()).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.UPDATE, periodic)
        scheduleBackgroundWork(0)
    }

    private fun scheduleBackgroundWork(delayMillis: Long) {
        val request = OneTimeWorkRequestBuilder<MemoizeSyncWorker>().setConstraints(connectivity())
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS).build()
        WorkManager.getInstance(context).enqueueUniqueWork(PENDING_WORK, ExistingWorkPolicy.KEEP, request)
    }

    private fun connectivity(): Constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun registerConnectivityObserver() {
        runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    graph.scope.launch {
                        ready.await()
                        if (engine != null) trigger()
                    }
                }

                override fun onLost(network: Network) {
                    val active = cm.activeNetwork
                    val caps = active?.let { cm.getNetworkCapabilities(it) }
                    val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    if (!hasInternet) {
                        statusFlow.value = statusFlow.value.copy(online = false)
                    }
                }
            })
        }
    }

    companion object {
        private const val PERIODIC_WORK = "memoize-periodic-sync"
        private const val PENDING_WORK = "memoize-pending-sync"
    }
}
