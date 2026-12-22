package net.wastu.memoize.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import net.wastu.memoize.BuildConfig
import net.wastu.memoize.R
import net.wastu.memoize.data.NoteRepository
import net.wastu.memoize.data.NoteSpace

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(graph: AppGraph, snackbar: SnackbarHostState, onClose: () -> Unit) {
    val connection = graph.connection
    val settings by (connection?.settings ?: remember { MutableStateFlow(ConnectionSettings()) }).collectAsStateWithLifecycle()
    val status by (connection?.status ?: remember { MutableStateFlow(SyncStatus()) }).collectAsStateWithLifecycle()
    val server = rememberTextFieldState(settings.server)
    // Do not persist an unsubmitted token in Activity saved state.
    val token = remember { TextFieldState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var connecting by remember { mutableStateOf(false) }
    var editingConnection by remember { mutableStateOf(false) }
    var connectionError by remember { mutableStateOf<String?>(null) }
    var pendingConnect by remember { mutableStateOf<Pair<String, String>?>(null) }
    val performConnect: (String, String) -> Unit = { submittedServer, submittedToken ->
        connecting = true
        connectionError = null
        scope.launch {
            try {
                requireNotNull(connection) { "连接服务不可用" }.connect(submittedServer, submittedToken)
                token.edit { replace(0, length, "") }
                editingConnection = false
                snackbar.showSnackbar("已连接")
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                connectionError = formatConnectionError(exception, "无法连接到服务器")
            } finally {
                connecting = false
            }
        }
    }
    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingConnect
        pendingConnect = null
        if (granted) {
            if (pending != null) {
                performConnect(pending.first, pending.second)
            } else {
                scope.launch { runCatching { connection?.retry() } }
            }
        } else {
            connectionError = "需要「本地网络」权限才能连接局域网服务器，请在系统权限设置中允许后重试。"
        }
    }
    val updateStatus by (graph.updates?.status ?: remember { MutableStateFlow(UpdateStatus.Idle) }).collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        if (graph.updates != null && graph.updates?.status?.value is UpdateStatus.Idle) {
            runCatching { graph.updates?.check(context) }
        }
    }
    LaunchedEffect(status.needsAuthentication) { if (status.needsAuthentication) editingConnection = true }
    val repository by graph.repository.collectAsStateWithLifecycle()
    val spaces by remember(repository) { repository.observeSpaces() }.collectAsStateWithLifecycle(emptyList())
    var refreshingSpaces by remember { mutableStateOf(false) }
    var creatingSpace by remember { mutableStateOf(false) }
    var editingSpace by remember { mutableStateOf<NoteSpace?>(null) }
    var recoveryLimit by remember { mutableIntStateOf(NoteRepository.loadRecoveryLimit(context)) }
    var editingRecoveryLimit by remember { mutableStateOf(false) }
    var lastServer by remember { mutableStateOf(settings.server) }
    LaunchedEffect(settings.server) {
        if (server.text.toString() == lastServer) server.edit { replace(0, length, settings.server) }
        lastServer = settings.server
    }
    BackHandler(onBack = onClose)
    val headerScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding().nestedScroll(headerScroll.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("设置") },
                navigationIcon = { IconAction(R.drawable.ic_back, "返回笔记列表", action = onClose) },
                scrollBehavior = headerScroll,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface)
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SettingsHeading("账号连接")
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            val name = if (settings.connected) settings.account.ifBlank { "Memos 账号" } else "连接 Memos"
                            Surface(shape = MaterialShapes.Cookie7Sided.toShape(), color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                    if (settings.connected) Text(name.take(1).uppercase(), style = MaterialTheme.typography.titleLarge)
                                    else AppIcon(R.drawable.ic_public)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(if (settings.connected) settings.server else "配置 HTTP 局域网或 HTTPS 服务器以同步笔记。",
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        if (settings.connected && status.message.isNotBlank()) {
                            Text(status.message, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        }

                        if (status.needsAuthentication) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "凭据已失效，请重新连接以恢复同步。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .semantics { liveRegion = LiveRegionMode.Polite }
                                )
                            }
                        }

                        if (!settings.connected || editingConnection || status.needsAuthentication) {
                            OutlinedTextField(
                                state = server,
                                enabled = !connecting,
                                label = { Text("服务器地址") },
                                placeholder = { Text("http://192.168.1.x:5230 或 https://memos.example.com") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium
                            )
                            OutlinedSecureTextField(
                                state = token,
                                enabled = !connecting,
                                label = { Text("访问令牌（Access Token）") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        val submittedServer = server.text.toString()
                                        val submittedToken = token.text.toString()
                                        if (requiresLocalNetworkPermission(context)) {
                                            connectionError = null
                                            pendingConnect = submittedServer to submittedToken
                                            localNetworkPermissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
                                        } else {
                                            performConnect(submittedServer, submittedToken)
                                        }
                                    },
                                    enabled = !connecting && connection != null && server.text.isNotBlank() && token.text.isNotBlank(),
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = if (!settings.connected) Modifier.fillMaxWidth() else Modifier
                                ) {
                                    if (connecting) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(if (connecting) "正在连接…" else if (settings.connected) "重新连接" else "连接")
                                }
                                if (editingConnection && !status.needsAuthentication && settings.connected) {
                                    TextButton(
                                        enabled = !connecting,
                                        onClick = {
                                            editingConnection = false
                                            token.edit { replace(0, length, "") }
                                        }
                                    ) {
                                        Text("取消")
                                    }
                                }
                            }
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    enabled = !status.busy && connection != null,
                                    shapes = ButtonDefaults.shapes(),
                                    onClick = {
                                        if (requiresLocalNetworkPermission(context)) {
                                            connectionError = null
                                            pendingConnect = null
                                            localNetworkPermissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
                                            return@FilledTonalButton
                                        }
                                        connectionError = null
                                        scope.launch {
                                            try {
                                                connection?.retry()
                                                connectionError = null
                                            } catch (exception: Exception) {
                                                if (exception is CancellationException) throw exception
                                                connectionError = formatConnectionError(exception, "无法同步")
                                            }
                                        }
                                    }
                                ) {
                                    if (status.busy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(if (status.busy) "正在同步…" else "立即同步")
                                }
                                TextButton(
                                    enabled = !connecting,
                                    onClick = { editingConnection = true }
                                ) {
                                    Text("更改连接")
                                }
                            }
                        }

                        connectionError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .semantics { liveRegion = LiveRegionMode.Polite }
                                )
                            }
                        }
                    }
                }

                if (settings.connected) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SettingsHeading("空间管理")
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                enabled = !refreshingSpaces && connection != null && !status.needsAuthentication,
                                onClick = {
                                    refreshingSpaces = true
                                    scope.launch {
                                        try {
                                            connection?.refreshSpaces()
                                            snackbar.showSnackbar("空间列表已更新")
                                        } catch (e: Exception) {
                                            if (e is CancellationException) throw e
                                            snackbar.showSnackbar(e.message ?: "刷新空间列表失败")
                                        } finally {
                                            refreshingSpaces = false
                                        }
                                    }
                                }
                            ) {
                                Text(if (refreshingSpaces) "刷新中…" else "刷新")
                            }
                            FilledTonalButton(
                                enabled = connection != null && !status.needsAuthentication,
                                onClick = { creatingSpace = true },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text("新建空间")
                            }
                        }
                    }

                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (spaces.isEmpty()) {
                                Text(
                                    "暂无空间。你可以点击“新建空间”创建，或点击“刷新”同步服务端空间。",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(4.dp)
                                )
                            } else {
                                spaces.forEachIndexed { index, space ->
                                    if (index > 0) HorizontalDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { editingSpace = space }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                        ) {
                                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                                SpaceGlyph(
                                                    icon = space.icon,
                                                    size = 22.dp,
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                )
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    space.title,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (space.currentUserRole.equals("ADMIN", ignoreCase = true)) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.secondaryContainer
                                                    ) {
                                                        Text(
                                                            "管理员",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            if (space.description.isNotBlank()) {
                                                Text(
                                                    space.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Text(
                                            "编辑",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsHeading("维护与数据")

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    val currentStatus = updateStatus
                    SegmentedListItem(
                        onClick = {
                            scope.launch {
                                try {
                                    when (currentStatus) {
                                        is UpdateStatus.Available -> graph.updates?.downloadAndInstall(context)
                                        is UpdateStatus.ReadyToInstall -> graph.updates?.install(context)
                                        else -> {
                                            val result = graph.updates?.check(context)
                                            if (result != null) snackbar.showSnackbar(result)
                                        }
                                    }
                                } catch (exception: Exception) {
                                    if (exception is CancellationException) throw exception
                                    snackbar.showSnackbar(exception.message ?: "检查更新失败")
                                }
                            }
                        },
                        enabled = currentStatus !is UpdateStatus.Checking && currentStatus !is UpdateStatus.Downloading && graph.updates != null,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        supportingContent = {
                            when (currentStatus) {
                                is UpdateStatus.Available -> Text(
                                    "点击下载并在应用内安装更新",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                is UpdateStatus.Downloading -> {
                                    LinearProgressIndicator(
                                        progress = { currentStatus.progress },
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                                    )
                                }
                                is UpdateStatus.ReadyToInstall -> Text(
                                    "已下载完成，点击立即安装。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                is UpdateStatus.UpToDate -> Text(
                                    currentStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                is UpdateStatus.Error -> Text(
                                    currentStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                else -> Text(
                                    "检查 GitHub 上的最新版本",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        leadingContent = { AppIcon(R.drawable.ic_update) },
                        trailingContent = {
                            when (currentStatus) {
                                is UpdateStatus.Checking, is UpdateStatus.Downloading -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                                is UpdateStatus.ReadyToInstall -> Button(
                                    onClick = { graph.updates?.install(context) }
                                ) { Text("安装") }
                                is UpdateStatus.Available -> Button(
                                    onClick = {
                                        scope.launch {
                                            try { graph.updates?.downloadAndInstall(context) }
                                            catch (e: Exception) {
                                                if (e is CancellationException) throw e
                                                snackbar.showSnackbar(e.message ?: "下载更新失败")
                                            }
                                        }
                                    }
                                ) { Text("更新") }
                                else -> AppIcon(R.drawable.ic_chevron_right)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            when (currentStatus) {
                                is UpdateStatus.Checking -> "正在检查更新…"
                                is UpdateStatus.Available -> "发现新版本：MemoizeEx ${currentStatus.update.versionName}"
                                is UpdateStatus.Downloading -> "正在下载更新：${(currentStatus.progress * 100).toInt()}%"
                                is UpdateStatus.ReadyToInstall -> "MemoizeEx ${currentStatus.update.versionName} 已就绪"
                                else -> "检查更新"
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    SegmentedListItem(
                        onClick = { editingRecoveryLimit = true },
                        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 2),
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        supportingContent = {
                            Text(
                                if (recoveryLimit <= 0) "不限制每条笔记的历史版本数量" else "每个笔记最多保留 $recoveryLimit 个历史版本",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leadingContent = { AppIcon(R.drawable.ic_history) },
                        trailingContent = { AppIcon(R.drawable.ic_chevron_right) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("恢复版本保留数量", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                Text(
                    text = "MemoizeEx ${BuildConfig.VERSION_NAME}",
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (creatingSpace) {
        SpaceEditDialog(
            initial = null,
            onDismiss = { creatingSpace = false },
            onSave = { title, description, icon ->
                requireNotNull(connection).createSpace(title, description, icon)
                creatingSpace = false
                scope.launch { snackbar.showSnackbar("已创建空间「$title」") }
            }
        )
    }

    editingSpace?.let { target ->
        SpaceEditDialog(
            initial = target,
            onDismiss = { editingSpace = null },
            onSave = { title, description, icon ->
                requireNotNull(connection).updateSpace(target.name, title, description, icon)
                editingSpace = null
                scope.launch { snackbar.showSnackbar("已更新空间「$title」") }
            }
        )
    }

    if (editingRecoveryLimit) {
        RecoveryLimitDialog(
            current = recoveryLimit,
            onDismiss = { editingRecoveryLimit = false },
            onSelect = { chosen ->
                editingRecoveryLimit = false
                recoveryLimit = chosen
                NoteRepository.saveRecoveryLimit(context, chosen)
                scope.launch {
                    repository.pruneRecoveries(chosen)
                    val label = if (chosen <= 0) "已设为不限制保留数量" else "已设为每个笔记最多保留 $chosen 个历史版本"
                    snackbar.showSnackbar(label)
                }
            }
        )
    }
}

@Composable
private fun RecoveryLimitDialog(
    current: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val options = listOf(1 to "1 个", 3 to "3 个（默认）", 5 to "5 个", 10 to "10 个", 0 to "不限制")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("恢复版本保留数量") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "设置每条笔记在“恢复版本”中最多保留的历史版本数。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                for ((count, label) in options) {
                    val selected = current == count
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(count) },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                            if (selected) AppIcon(R.drawable.ic_check, "已选择")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun SpaceEditDialog(
    initial: NoteSpace?,
    onDismiss: () -> Unit,
    onSave: suspend (title: String, description: String, icon: String) -> Unit,
) {
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember(initial) { mutableStateOf(initial?.description.orEmpty()) }
    var icon by remember(initial) { mutableStateOf(initial?.icon.orEmpty()) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (initial == null) "新建空间" else "编辑空间") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    enabled = !saving,
                    label = { Text("空间名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "空间图标",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(SPACE_ICON_PRESETS, key = { it }) { preset ->
                        val selected = icon.trim().removePrefix("lucide:").equals(preset, ignoreCase = true)
                        Surface(
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(40.dp).clickable(enabled = !saving) { icon = preset },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                SpaceGlyph(icon = preset, size = 20.dp)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = icon,
                    onValueChange = { icon = it },
                    enabled = !saving,
                    label = { Text("自定义 Emoji 或图标名（可选）") },
                    placeholder = { Text("例如 📁、🚀 或 lightbulb") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    enabled = !saving,
                    label = { Text("简介（可选）") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving && title.isNotBlank(),
                onClick = {
                    saving = true
                    error = null
                    scope.launch {
                        try {
                            onSave(title.trim(), description.trim(), icon.trim())
                        } catch (e: Exception) {
                            if (e is CancellationException) throw e
                            error = e.message ?: "保存失败，请重试"
                        } finally {
                            saving = false
                        }
                    }
                }
            ) {
                Text(if (saving) "保存中…" else "保存")
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun SettingsHeading(label: String) {
    Text(label, Modifier.padding(start = 4.dp, top = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
}
