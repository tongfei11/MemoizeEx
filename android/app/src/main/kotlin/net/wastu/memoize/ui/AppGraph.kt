package net.wastu.memoize.ui

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import net.wastu.memoize.data.NoteAttachment
import net.wastu.memoize.data.NoteRepository
import net.wastu.memoize.data.NoteSpace
import net.wastu.memoize.attachments.MemoizeAttachmentService
import net.wastu.memoize.sync.MemoizeConnectionService
import net.wastu.memoize.updates.GitHubUpdateService
import net.wastu.memoize.updates.AndroidUpdate
import java.io.File

data class ConnectionSettings(val server: String = "", val account: String = "", val connected: Boolean = false)
data class SyncStatus(
    val message: String = "保存在本设备",
    val busy: Boolean = false,
    val needsAuthentication: Boolean = false,
    val online: Boolean = false,
)

interface ConnectionService {
    val settings: StateFlow<ConnectionSettings>
    val status: StateFlow<SyncStatus>
    suspend fun connect(server: String, token: String)
    suspend fun retry()
    suspend fun sync(force: Boolean = true): Boolean
    suspend fun refreshSpaces(): List<NoteSpace> = emptyList()
    suspend fun createSpace(title: String, description: String = "", icon: String = ""): NoteSpace =
        throw UnsupportedOperationException("当前连接不支持空间管理")
    suspend fun updateSpace(name: String, title: String, description: String = "", icon: String = ""): NoteSpace =
        throw UnsupportedOperationException("当前连接不支持空间管理")
}

interface AttachmentService {
    suspend fun import(repository: NoteRepository, noteId: String, uri: Uri): NoteAttachment
    suspend fun open(context: Context, repository: NoteRepository, attachment: NoteAttachment)
}

sealed interface UpdateStatus {
    object Idle : UpdateStatus
    object Checking : UpdateStatus
    data class Available(val update: AndroidUpdate) : UpdateStatus
    data class Downloading(val update: AndroidUpdate, val progress: Float) : UpdateStatus
    data class ReadyToInstall(val update: AndroidUpdate, val file: File) : UpdateStatus
    data class UpToDate(val message: String = "MemoizeEx 已是最新版本。") : UpdateStatus
    data class Error(val message: String) : UpdateStatus
}

interface UpdateService {
    val status: StateFlow<UpdateStatus>
    suspend fun check(context: Context): String
    suspend fun downloadAndInstall(context: Context)
    fun install(context: Context)
}

/** Process-wide dependencies. Adapters install themselves without exposing transport/SQL to UI. */
class AppGraph(val context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val repository = MutableStateFlow(NoteRepository.open(context))
    var connection: ConnectionService? = null
    var attachments: AttachmentService? = MemoizeAttachmentService(context) { repository, attachment, destination ->
        requireNotNull(connection as? MemoizeConnectionService) { "请先在设置中连接服务器后再下载文件，已缓存的原始文件可离线查看。" }
            .downloadAttachment(repository, attachment, destination)
    }
    var updates: UpdateService? = GitHubUpdateService()
    var refreshWidgets: (suspend () -> Unit)? = null
    val importingNotes = MutableStateFlow<Map<String, String>>(emptyMap())

    init { connection = MemoizeConnectionService(this) }

    fun setNoteImporting(noteId: String, label: String?) {
        importingNotes.update { current ->
            if (label == null) current - noteId else current + (noteId to label)
        }
    }

    suspend fun awaitRepository(): NoteRepository =
        (connection as? MemoizeConnectionService)?.awaitRepository() ?: repository.value
}
