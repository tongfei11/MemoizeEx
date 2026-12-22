package net.wastu.memoize.ui

import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.flow.MutableStateFlow
import net.wastu.memoize.data.NoteAttachment
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import android.content.ClipData
import android.content.ClipboardManager
import net.wastu.memoize.data.NoteLocation
import net.wastu.memoize.location.LocationService
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import net.wastu.memoize.data.NoteVisibility
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.wastu.memoize.R
import net.wastu.memoize.data.EditSnapshot
import net.wastu.memoize.data.LiteralSearch
import net.wastu.memoize.data.Note
import net.wastu.memoize.data.NoteRepository
import net.wastu.memoize.data.NoteSpace
import net.wastu.memoize.data.NoteState
import net.wastu.memoize.data.TextMatch
import net.wastu.memoize.sync.LinkTitleFetcher

private data class ObservedNote(val account: String, val id: String, val note: Note?)

@Composable
fun NoteEditor(graph: AppGraph, notes: NoteRepository, id: String, query: String, focus: Boolean,
    snackbar: SnackbarHostState, onReplace: (String) -> Unit, onClose: () -> Unit, sessionKey: String = id) {
    val attachments = remember(notes, sessionKey) { AttachmentActions() }
    DisposableEffect(attachments) { onDispose { attachments.cancel() } }
    val observed by remember(notes, id) { notes.observeNote(id).map { ObservedNote(notes.account, id, it) } }.collectAsStateWithLifecycle(null)
    // Flow state retains its last emission while a new identity's collector starts. A previous
    // missing row must never close the new recovered editor before that row is loaded.
    val matching = observed?.takeIf { it.account == notes.account && it.id == id }
    val note = matching?.note
    val initial by produceState<Note?>(null, notes.account, sessionKey) { value = notes.get(id) }
    var lastCommitted by remember(notes, sessionKey) { mutableStateOf<Note?>(null) }
    LaunchedEffect(initial) { if (lastCommitted == null) lastCommitted = initial }
    LaunchedEffect(note) { note?.let { lastCommitted = it } }
    val current = note ?: lastCommitted
    val missing = matching != null && note == null
    LaunchedEffect(missing, current) {
        if (missing && current == null) {
            onClose()
            graph.scope.launch { snackbar.showSnackbar("当前账号下无法打开此笔记") }
        }
    }
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val memory: NativeEditorMemory = viewModel(factory = remember {
        viewModelFactory { initializer { NativeEditorMemory() } }
    })
    // A recovered ID changes persistence identity without replacing the native editing session.
    key(notes.account, sessionKey) { EditorContent(graph, notes, current, missing, query, focus, snackbar, attachments, memory, sessionKey, onReplace, onClose) }
}

/** File jobs survive a recovered-note ID replacement, but leave with their editor. */
private class AttachmentActions {
    var label by mutableStateOf<String?>(null)
        private set
    val busy: Boolean get() = label != null
    private var job: Job? = null

    fun start(scope: CoroutineScope, label: String, onError: suspend (Exception) -> Unit, action: suspend () -> Unit) {
        if (busy) return
        this.label = label
        job = scope.launch {
            val failure = try { action(); null }
            catch (error: CancellationException) { throw error }
            catch (error: Exception) { error }
            finally { this@AttachmentActions.label = null; job = null }
            failure?.let { onError(it) }
        }
    }

    fun cancel() { job?.cancel() }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalCoroutinesApi::class)
@Composable
private fun EditorContent(graph: AppGraph, notes: NoteRepository, note: Note, missing: Boolean, query: String, focus: Boolean,
    snackbar: SnackbarHostState, attachments: AttachmentActions, memory: NativeEditorMemory, sessionKey: String, onReplace: (String) -> Unit, onClose: () -> Unit) {
    val firstHit = remember(note.id, query, focus) { if (focus) null else LiteralSearch.ranges(note.content, query).firstOrNull() }
    val retained = remember(notes, sessionKey) {
        memory.acquire(notes.account, sessionKey) {
            RetainedNativeEditor(notes.account, sessionKey,
                NativeSourceState(note, TextRange(firstHit?.start ?: note.selectionStart, firstHit?.end ?: note.selectionEnd)),
                EditorSession(notes, note, graph.scope), graph.scope)
        }
    }
    val state = retained.source
    val session = retained.session
    val lifecycleOwner = LocalLifecycleOwner.current
    val leave: () -> Unit = { memory.release(retained, null); onClose() }
    val saveStatus by session.status.collectAsStateWithLifecycle()
    LaunchedEffect(saveStatus.replacementId) { saveStatus.replacementId?.takeIf { it != note.id }?.let(onReplace) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var history by rememberSaveable(note.id) { mutableStateOf(false) }
    var attachmentChoice by remember { mutableStateOf(false) }
    var spacePickerOpen by remember { mutableStateOf(false) }
    val spaces by remember(notes) { notes.observeSpaces() }.collectAsStateWithLifecycle(emptyList())
    val currentSpace = remember(spaces, note.space) { note.space?.let { name -> spaces.firstOrNull { it.name == name } } }
    val spaceTitle = remember(note.space, currentSpace) {
        note.space?.let { raw -> currentSpace?.title ?: raw.removePrefix("spaces/") }
    }
    var leaving by remember { mutableStateOf(false) }
    var finalized by remember { mutableStateOf(false) }
    val attemptedUrls = remember(sessionKey) { mutableSetOf<String>() }
    var activeLinkTap by remember { mutableStateOf<LinkTapInfo?>(null) }
    var editingLink by remember { mutableStateOf<LinkHit?>(null) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Plain holder: publishing a new styling window must restyle the native view, not recompose the screen.
    val display = remember { arrayOf(DisplayStyles(state.text, query, emptyList())) }
    fun snapshot() = state.snapshot()
    val currentPalette = remember { object { var value: SourcePalette? = null } }

    LaunchedEffect(state) {
        snapshotFlow { snapshot() to state.characterEpoch }.collect { (edit, epoch) -> session.submit(edit, epoch) }
    }
    SideEffect {
        state.firstLayout = { visible ->
            val palette = currentPalette.value
            // Bounded: list context is parsed from the top of the note on the main thread.
            if (palette != null && visible.max <= 100_000) {
                val styles = windowStyles(state.text, query, visible.min / 512 * 512, (visible.max + 511) / 512 * 512)
                display[0] = styles
                state.style(styles, palette)
            }
        }
    }
    LaunchedEffect(state, query) {
        var styledInput: CharSequence? = null
        var styledWindow = IntRange.EMPTY
        snapshotFlow {
            Triple(state.text, state.viewport.min / 512 * 512, (state.viewport.max + 511) / 512 * 512)
        }.mapLatest { (input, start, end) ->
            // Edits restyle at once with a narrow window so typed Markdown never shows a stale frame.
            // Scrolling restyles a wider band, and only waits while the screen is still inside the
            // styled one; a fling that reaches plain text restyles mid-flight instead of at the end.
            val scrolled = input === styledInput
            if (scrolled && start >= styledWindow.first && end <= styledWindow.last) delay(120)
            val margin = if (scrolled) 2_048 else 0
            styledInput = input
            withContext(Dispatchers.Default) { sourceStyles(input, query, start - margin, end + margin) }.also {
                styledWindow = (start - margin - 512).coerceAtLeast(0)..(end + margin + 512)
            }
        }.collect { styles ->
            display[0] = styles
            if (styles.input === state.text && styles.query == query) currentPalette.value?.let { state.style(styles, it) }
        }
    }
    LaunchedEffect(state, firstHit) {
        if (firstHit == null) return@LaunchedEffect
        snapshotFlow { state.viewport.length > 0 }.collect { shown ->
            if (shown && !retained.initialMatchShown) {
                retained.initialMatchShown = true
                state.reveal(firstHit.start)
            }
        }
    }
    LaunchedEffect(note, state.characterEpoch, state.composition, state.commandReady, saveStatus.receipt) {
        // Only an accepted clean native replacement advances the persistence origin.
        // An open native batch may publish characters for autosave while withholding commands.
        state.acceptIncoming(note, session)
    }
    LaunchedEffect(focus) {
        if (focus) state.focus()
    }
    LaunchedEffect(state, sessionKey) {
        snapshotFlow { Triple(state.text, state.composition == null && state.commandReady, leaving) }
            .mapLatest { (text, ready, isLeaving) ->
                if (!ready || isLeaving) return@mapLatest null
                val candidate = findBareLinks(text).firstOrNull { it.url !in attemptedUrls } ?: return@mapLatest null
                delay(if (focus) 850L else 250L)
                if (state.text != text || state.composition != null || !state.commandReady || leaving) return@mapLatest null
                attemptedUrls += candidate.url
                val title = LinkTitleFetcher.fetch(candidate.url) ?: return@mapLatest null
                candidate.url to title
            }
            .collect { resolved ->
                val (url, title) = resolved ?: return@collect
                if (leaving || !state.commandReady || state.composition != null) return@collect
                val hit = findBareLinks(state.text).firstOrNull { it.url == url } ?: return@collect
                val replacement = formatMarkdownLink(title, hit.url)
                state.edit(linkReplacementEdit(state.selection, hit.range, replacement))
            }
    }
    val finishSnapshot by rememberUpdatedState<() -> EditSnapshot?>({
        if (finalized) null else snapshot().takeUnless { missing && it.content == note.content }
    })
    DisposableEffect(session) {
        onDispose {
            if ((lifecycleOwner as? android.app.Activity)?.isChangingConfigurations != true) {
                memory.release(retained, finishSnapshot())
            }
        }
    }
    LaunchedEffect(missing, leaving, finalized) {
        if (missing && !leaving && !finalized && snapshot().content == note.content) {
            finalized = true
            state.hideKeyboard()
            leave()
            if (!note.isBlankDraft && note.content.isNotBlank()) {
                graph.scope.launch { snackbar.showSnackbar("此笔记已被移除，可在“恢复版本”中找回。") }
            }
        }
    }
    val close: () -> Unit = {
        if (!leaving) {
            leaving = true
            scope.launch {
                try {
                    val currentSnapshot = snapshot()
                    if (!missing || currentSnapshot.content != note.content) {
                        val saved = session.flush(currentSnapshot, state.characterEpoch)
                        if (saved.id !in graph.importingNotes.value) {
                            finalized = true
                            notes.discardBlankDraft(saved.id)
                        }
                    }
                    state.hideKeyboard()
                    finalized = true
                    leave()
                } catch (exception: Exception) {
                    if (exception is kotlinx.coroutines.CancellationException) throw exception
                    snackbar.showSnackbar(exception.message ?: "无法保存，你的文字仍保留在页面中。")
                } finally { leaving = false }
            }
        }
    }
    BackHandler(onBack = close)

    val import: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) {
            attachments.start(graph.scope, "正在复制文件…", { exception ->
                snackbar.showSnackbar(exception.message ?: "无法添加此文件，请重新选择。")
            }) {
                val saved = session.flush(snapshot(), state.characterEpoch)
                requireNotNull(graph.attachments) { "附件功能不可用" }.import(notes, saved.id, uri)
            }
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia(), import)
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), import)
    var sharePublicModal by remember { mutableStateOf(false) }
    val serverConfig by (graph.connection?.settings ?: remember { MutableStateFlow(ConnectionSettings()) }).collectAsStateWithLifecycle()
    var locationDialogOpen by remember { mutableStateOf(false) }
    var pendingLocation by remember { mutableStateOf<NoteLocation?>(null) }
    val fetchAndOpenLocation: () -> Unit = {
        scope.launch {
            val loc = LocationService.getCurrentLocation(context)
            pendingLocation = loc ?: NoteLocation("", 0.0, 0.0)
            locationDialogOpen = true
        }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchAndOpenLocation()
        } else {
            pendingLocation = NoteLocation("", 0.0, 0.0)
            locationDialogOpen = true
        }
    }
    val requestLocation: () -> Unit = {
        if (LocationService.hasPermission(context)) {
            fetchAndOpenLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }
    val colors = MaterialTheme.colorScheme
    val palette = SourcePalette(colors.primary.toArgb(), colors.secondary.toArgb(), colors.tertiary.toArgb(),
        colors.surfaceContainerHigh.toArgb(), colors.onTertiaryContainer.toArgb(), colors.tertiaryContainer.toArgb(),
        colors.sourceSyntaxColor().toArgb(), colors.sourceSyntaxColor(active = true).toArgb())
    currentPalette.value = palette
    LaunchedEffect(palette, query) {
        val styles = display[0]
        if (styles.input === state.text && styles.query == query) state.style(styles, palette)
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { rootCoords = it }) {
    Scaffold(modifier = Modifier.fillMaxSize().imePadding(), topBar = {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (spaces.isNotEmpty() || spaceTitle != null) {
                        Surface(
                            shape = CircleShape,
                            color = if (spaceTitle != null) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.clickable { spacePickerOpen = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                if (spaceTitle != null) {
                                    SpaceGlyph(
                                        icon = currentSpace?.icon.orEmpty(),
                                        size = 13.dp,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = spaceTitle ?: "无空间",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (spaceTitle != null) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (note.pinned) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.clickable {
                                scope.launch {
                                    try {
                                        val updated = notes.togglePinned(note.id)
                                        snackbar.showSnackbar(if (updated.pinned) "已置顶" else "已取消置顶")
                                    } catch (e: Exception) {
                                        if (e is CancellationException) throw e
                                        snackbar.showSnackbar(e.message ?: "无法更新置顶状态")
                                    }
                                }
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_pin),
                                    contentDescription = "已置顶",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "置顶",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                    if (note.visibility == NoteVisibility.PUBLIC) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.clickable { sharePublicModal = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_public),
                                    contentDescription = "公开笔记",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "公开",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = { IconAction(R.drawable.ic_back, "返回笔记列表", !leaving, close) },
            actions = {
                val inputMode = LocalInputModeManager.current.inputMode
                val historyButtonModifier = Modifier.focusProperties { canFocus = inputMode == InputMode.Keyboard }
                IconButton(onClick = state::undo, enabled = !leaving && state.canUndo, modifier = historyButtonModifier) {
                    AppIcon(R.drawable.ic_undo, "撤销")
                }
                IconButton(onClick = state::redo, enabled = !leaving && state.canRedo, modifier = historyButtonModifier) {
                    AppIcon(R.drawable.ic_redo, "重做")
                }
                IconAction(R.drawable.ic_more, "笔记选项") { menu = true }
                DropdownMenu(
                    expanded = menu,
                    onDismissRequest = { menu = false },
                    modifier = Modifier.widthIn(min = 200.dp, max = 280.dp),
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (saveStatus.saving) "正在保存…" else "已保存 • ${timestamp(note.updatedAt)}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        leadingIcon = {
                            if (saveStatus.saving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                AppIcon(R.drawable.ic_check)
                            }
                        },
                        onClick = {},
                        enabled = false,
                        colors = MenuDefaults.itemColors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Text(if (note.pinned) "取消置顶" else "置顶笔记") },
                        leadingIcon = { AppIcon(if (note.pinned) R.drawable.ic_pin_off else R.drawable.ic_pin) },
                        onClick = {
                            menu = false
                            scope.launch {
                                try {
                                    val updated = notes.togglePinned(note.id)
                                    snackbar.showSnackbar(if (updated.pinned) "已置顶" else "已取消置顶")
                                } catch (e: Exception) {
                                    if (e is CancellationException) throw e
                                    snackbar.showSnackbar(e.message ?: "无法更新置顶状态")
                                }
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(if (spaceTitle != null) "所属空间：$spaceTitle" else "所属空间：无")
                        },
                        leadingIcon = {
                            if (spaceTitle != null) SpaceGlyph(currentSpace?.icon.orEmpty(), size = 20.dp)
                            else AppIcon(R.drawable.ic_space_inbox)
                        },
                        onClick = {
                            menu = false
                            spacePickerOpen = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("分享与可见性") },
                        leadingIcon = { AppIcon(R.drawable.ic_share) },
                        onClick = {
                            menu = false
                            sharePublicModal = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (note.state == NoteState.NORMAL) "归档" else "取消归档") },
                        leadingIcon = { AppIcon(R.drawable.ic_archive) },
                        onClick = {
                            menu = false
                            leaving = true
                            scope.launch {
                                try {
                                    val saved = session.flush(snapshot(), state.characterEpoch)
                                    notes.setState(saved.id, if (note.state == NoteState.NORMAL) NoteState.ARCHIVED else NoteState.NORMAL)
                                    finalized = true
                                    leave()
                                } catch (exception: Exception) {
                                    if (exception is kotlinx.coroutines.CancellationException) throw exception
                                    snackbar.showSnackbar(exception.message ?: "无法更新笔记状态")
                                } finally { leaving = false }
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("恢复版本") },
                        leadingIcon = { AppIcon(R.drawable.ic_history) },
                        onClick = { menu = false; history = true }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    DropdownMenuItem(
                        text = { Text("删除", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { AppIcon(R.drawable.ic_delete, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menu = false
                            leaving = true
                            graph.scope.launch {
                                try {
                                    val saved = session.flush(snapshot(), state.characterEpoch)
                                    if (saved.isBlankDraft) {
                                        finalized = true
                                        notes.discardBlankDraft(saved.id)
                                        state.hideKeyboard(); leave()
                                    } else {
                                        val deadline = notes.markDeleted(saved.id)
                                        finalized = true
                                        state.hideKeyboard(); leave()
                                        showUndoUntil(snackbar, "已删除笔记", deadline, onUndo = { notes.undoDelete(saved.id) })
                                    }
                                } catch (exception: Exception) {
                                    if (exception is kotlinx.coroutines.CancellationException) throw exception
                                    snackbar.showSnackbar(exception.message ?: "无法删除此笔记")
                                } finally { leaving = false }
                            }
                        }
                    )
                }
            }
        )
    }, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 760.dp).fillMaxSize()) {
            NativeSourceField(
                state = state,
                enabled = !leaving,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onLinkClick = { activeLinkTap = it },
            )
            note.location?.let { loc ->
                EditorLocationChip(
                    location = loc,
                    onOpen = { target ->
                        val geoUri = "geo:${target.latitude},${target.longitude}?q=${target.latitude},${target.longitude}(${Uri.encode(target.placeholder)})".toUri()
                        val intent = Intent(Intent.ACTION_VIEW, geoUri)
                        runCatching { context.startActivity(intent) }.onFailure {
                            val webUri = "https://www.google.com/maps/search/?api=1&query=${target.latitude},${target.longitude}".toUri()
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
                        }
                    },
                    onRemove = {
                        scope.launch {
                            try {
                                val saved = session.flush(snapshot(), state.characterEpoch)
                                notes.setLocation(saved.id, null)
                                snackbar.showSnackbar("已移除位置")
                            } catch (e: Exception) {
                                if (e is CancellationException) throw e
                                snackbar.showSnackbar(e.message ?: "无法移除位置")
                            }
                        }
                    }
                )
            }
            var previewImage by remember { mutableStateOf<NoteAttachment?>(null) }
            val importingLabel by remember(note.id) {
                graph.importingNotes.map { it[note.id] }
            }.collectAsStateWithLifecycle(null)
            val transferBusy = attachments.busy || importingLabel != null
            val transferLabel = attachments.label ?: importingLabel
            EditorAttachmentStrip(
                attachments = note.attachments,
                repository = notes,
                server = serverConfig.server,
                busy = transferBusy,
                onOpen = { attachment ->
                    if (attachment.isImage) {
                        previewImage = attachment
                    } else {
                        attachments.start(graph.scope, "正在打开 ${attachment.filename}…", { exception ->
                            snackbar.showSnackbar(exception.message ?: "无法打开此文件，请重试。")
                        }) {
                            requireNotNull(graph.attachments) { "附件功能不可用" }.open(context, notes, attachment)
                        }
                    }
                },
                onRemove = { attachment ->
                    attachments.start(graph.scope, "正在移除文件…", { exception ->
                        snackbar.showSnackbar(exception.message ?: "无法移除此文件，请重试。")
                    }) {
                        val saved = session.flush(snapshot(), state.characterEpoch)
                        val current = saved.attachments.firstOrNull { it.id == attachment.id }
                            ?: saved.attachments.firstOrNull {
                                it.filename == attachment.filename && it.mimeType == attachment.mimeType && it.size == attachment.size &&
                                    ((attachment.localPath != null && it.localPath == attachment.localPath) ||
                                        (attachment.remoteName != null && it.remoteName == attachment.remoteName))
                            }
                            ?: error("此文件已不再附加于该笔记。")
                        notes.removeAttachment(saved.id, current.id)
                        val deadline = notes.attachmentCleanup().firstOrNull { it.noteId == saved.id && it.attachment.id == current.id }?.deleteAfter
                        graph.scope.launch {
                            try {
                                if (deadline == null) snackbar.showSnackbar("已移除附件，原始文件可在“恢复版本”找回。")
                                else showUndoUntil(snackbar, "已移除附件", deadline,
                                    onUndo = { notes.undoRemoveAttachment(saved.id, current.id) },
                                    expiredMessage = "撤销已超时，文件仍可在“恢复版本”中找回。")
                            } catch (error: CancellationException) { throw error }
                            catch (_: Exception) { snackbar.showSnackbar("无法恢复此文件，原始文件仍保留在“恢复版本”中。") }
                        }
                    }
                }
            )
            MediaLightboxDialog(
                attachment = previewImage,
                repository = notes,
                server = serverConfig.server,
                onDismiss = { previewImage = null }
            )
            saveStatus.error?.let { message ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), color = colors.error)
                    TextButton(onClick = { scope.launch { runCatching { session.flush(snapshot(), state.characterEpoch) } } }) { Text("重试保存") }
                }
            }
            note.error?.let { message ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
                    Text(message, Modifier.weight(1f), color = colors.error, maxLines = 3)
                    TextButton(onClick = { history = true }) { Text("恢复") }
                }
            }
            if (transferBusy) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(transferLabel.orEmpty(), Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    CircularProgressIndicator(Modifier.padding(12.dp).size(20.dp), strokeWidth = 2.dp)
                    if (attachments.busy) {
                        TextButton(onClick = attachments::cancel, modifier = Modifier.semantics { contentDescription = "取消文件操作" }) { Text("取消") }
                    }
                }
            }
            // Scaffold's imePadding owns the keyboard inset. This row shares the resized
            // content viewport and does not apply a second IME or navigation-bar inset.
            // A visible floating IME can report zero bottom inset. Visibility selects
            // the controls; Scaffold still owns any space needed by a docked IME.
            if (WindowInsets.isImeVisible) {
                EditorFormattingBar(state, enabled = !leaving,
                    canAttach = graph.attachments != null && !transferBusy,
                    onAttach = { state.hideKeyboard(); attachmentChoice = true })
            } else Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                FilledTonalButton(enabled = graph.attachments != null && !transferBusy && !leaving, onClick = {
                    state.hideKeyboard()
                    attachmentChoice = true
                }, shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "添加附件" }) {
                    AppIcon(R.drawable.ic_attach)
                    Text("添加附件", Modifier.padding(start = 8.dp))
                }
            }
        }
        }
    }
    if (attachmentChoice) AttachmentChoiceSheet(
        onDismiss = { attachmentChoice = false },
        onPhoto = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
        onFile = { filePicker.launch(arrayOf("*/*")) },
        onLocation = requestLocation
    )
    if (locationDialogOpen && pendingLocation != null) {
        LocationEditDialog(
            initial = pendingLocation!!,
            onDismiss = { locationDialogOpen = false; pendingLocation = null },
            onConfirm = { loc ->
                locationDialogOpen = false
                pendingLocation = null
                scope.launch {
                    try {
                        val saved = session.flush(snapshot(), state.characterEpoch)
                        notes.setLocation(saved.id, loc)
                        snackbar.showSnackbar("已添加位置")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        snackbar.showSnackbar(e.message ?: "无法添加位置")
                    }
                }
            }
        )
    }
    if (spacePickerOpen) {
        SpacePickerSheet(
            spaces = spaces,
            selectedSpace = note.space,
            onDismiss = { spacePickerOpen = false },
            onSelect = { targetSpace ->
                spacePickerOpen = false
                scope.launch {
                    try {
                        val saved = session.flush(snapshot(), state.characterEpoch)
                        notes.setSpace(saved.id, targetSpace)
                        val title = targetSpace?.let { name -> spaces.firstOrNull { it.name == name }?.title ?: name.removePrefix("spaces/") }
                        snackbar.showSnackbar(if (title != null) "已移入空间「$title」" else "已移出空间")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        snackbar.showSnackbar(e.message ?: "无法切换所属空间")
                    }
                }
            }
        )
    }
    if (sharePublicModal) {
        val publicUrl = remember(serverConfig.server, note.remoteName) {
            val server = serverConfig.server.trim().trimEnd('/')
            val remote = note.remoteName?.removePrefix("memos/")
            if (server.isNotBlank() && !remote.isNullOrBlank()) {
                "$server/memos/$remote"
            } else null
        }
        PublicShareSheet(
            visibility = note.visibility,
            inSpace = note.space != null,
            publicUrl = publicUrl,
            onDismiss = { sharePublicModal = false },
            onSelectVisibility = { next ->
                scope.launch {
                    try {
                        val saved = session.flush(snapshot(), state.characterEpoch)
                        notes.setVisibility(saved.id, next)
                        graph.connection?.sync(force = true)
                        val label = when (next) {
                            NoteVisibility.PUBLIC -> "已设为公开可见"
                            NoteVisibility.SPACE -> "已设为仅空间成员可见"
                            NoteVisibility.PROTECTED -> "已设为登录后可见"
                            NoteVisibility.PRIVATE -> "已设为仅自己可见"
                        }
                        snackbar.showSnackbar(label)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        snackbar.showSnackbar(e.message ?: "无法更新可见性")
                    }
                }
            }
        )
    }
    if (history) RecoveryBrowser(notes, noteId = note.id, onDismiss = { history = false }, onRestore = { recovery ->
        check(state.commandReady) { "请先完成当前输入再恢复版本。" }
        leaving = true
        try {
            session.flush(snapshot(), state.characterEpoch)
            val restored = notes.restoreRecovery(recovery.noteId, recovery.id)
            if (restored.id == note.id) {
                check(state.replace(restored.content, TextRange(restored.selectionStart.coerceAtMost(restored.content.length),
                    restored.selectionEnd.coerceAtMost(restored.content.length)))) { "当前尚无法替换编辑器内容。" }
                session.acceptRemote(restored, state.characterEpoch)
                state.observedContent = restored.content
            } else onReplace(restored.id)
            history = false
            scope.launch { snackbar.showSnackbar("已恢复该版本") }
        } finally { leaving = false }
    })
    activeLinkTap?.let { tap ->
        val rootOffset = rootCoords?.positionInWindow() ?: Offset.Zero
        val anchorX = (tap.windowX - rootOffset.x).roundToInt().coerceAtLeast(0)
        val anchorY = (tap.windowY - rootOffset.y).roundToInt().coerceAtLeast(0)
        Box(Modifier.offset { IntOffset(anchorX, anchorY) }.size(0.dp)) {
            LinkActionMenu(
                expanded = true,
                onDismiss = { activeLinkTap = null },
                onEdit = { editingLink = tap.hit },
                onRefreshTitle = {
                    val target = tap.hit
                    scope.launch {
                        val title = LinkTitleFetcher.fetch(target.url)
                        if (title != null) {
                            val currentText = state.text
                            val range = currentLinkRange(currentText, target)
                            if (range != null) {
                                state.edit(linkReplacementEdit(state.selection, range, formatMarkdownLink(title, target.url)))
                                snackbar.showSnackbar("已更新链接标题")
                            }
                        } else {
                            snackbar.showSnackbar("未能获取网页标题")
                        }
                    }
                },
                onOpenBrowser = { openUrlInBrowser(context, tap.hit.url) },
            )
        }
    }
    editingLink?.let { target ->
        LinkEditDialog(
            initialTitle = target.title.orEmpty(),
            initialUrl = target.url,
            onDismiss = { editingLink = null },
            onSave = { newTitle, newUrl ->
                editingLink = null
                val cleanUrl = normalizeLinkUrl(newUrl)
                if (newTitle.isBlank()) attemptedUrls += cleanUrl
                val replacement = formatMarkdownLink(newTitle, cleanUrl)
                val range = currentLinkRange(state.text, target)
                if (range != null) {
                    state.edit(linkReplacementEdit(state.selection, range, replacement))
                }
            },
        )
    }
    }
}

private fun currentLinkRange(source: String, target: LinkHit): TextMatch? {
    if (target.range.end <= source.length && target.range.start >= 0) {
        val candidate = parseLinkHit(source.substring(target.range.start, target.range.end), target.range)
        if (candidate.url == target.url) return target.range
    }
    val bare = findBareLinks(source).firstOrNull { it.url == target.url }
    if (bare != null) return bare.range
    val idx = source.indexOf(target.url)
    return if (idx >= 0) {
        val lineStart = source.lastIndexOf('\n', idx).let { if (it < 0) 0 else it + 1 }
        val lineEnd = source.indexOf('\n', idx).let { if (it < 0) source.length else it }
        val line = source.substring(lineStart, lineEnd)
        val styles = windowStyles(line, "", 0, line.length)
        findLinkHitAt(styles, idx - lineStart)?.let { TextMatch(lineStart + it.range.start, lineStart + it.range.end) }
    } else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpacePickerSheet(
    spaces: List<NoteSpace>,
    selectedSpace: String?,
    onDismiss: () -> Unit,
    onSelect: (String?) -> Unit,
) {
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    fun choose(spaceName: String?) {
        if (choosing) return
        choosing = true
        scope.launch { sheet.hide(); onDismiss(); onSelect(spaceName) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text("选择所属空间", Modifier.padding(bottom = 16.dp), style = MaterialTheme.typography.headlineSmall)
            val total = 1 + spaces.size
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                item(key = "space-none") {
                    SegmentedListItem(
                        onClick = { choose(null) },
                        enabled = !choosing,
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = total),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = if (selectedSpace == null) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer
                        ),
                        leadingContent = { AppIcon(R.drawable.ic_space_inbox) },
                        trailingContent = { if (selectedSpace == null) AppIcon(R.drawable.ic_check, "已选择") },
                        supportingContent = { Text("仅保留为个人笔记，不归属于任何空间", style = MaterialTheme.typography.bodySmall) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("无空间（移出空间）")
                    }
                }
                items(spaces.size, key = { idx -> spaces[idx].name }) { index ->
                    val space = spaces[index]
                    val isSelected = selectedSpace == space.name
                    SegmentedListItem(
                        onClick = { choose(space.name) },
                        enabled = !choosing,
                        shapes = ListItemDefaults.segmentedShapes(index = index + 1, count = total),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer
                        ),
                        leadingContent = { SpaceGlyph(space.icon, size = 22.dp) },
                        trailingContent = { if (isSelected) AppIcon(R.drawable.ic_check, "已选择") },
                        supportingContent = space.description.takeIf { it.isNotBlank() }?.let { desc ->
                            { Text(desc, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(space.title)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachmentChoiceSheet(
    onDismiss: () -> Unit,
    onPhoto: () -> Unit,
    onFile: () -> Unit,
    onLocation: () -> Unit,
) {
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    var choosing by remember { mutableStateOf(false) }
    fun choose(action: () -> Unit) {
        if (choosing) return
        choosing = true
        scope.launch { sheet.hide(); onDismiss(); action() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text("添加到笔记", Modifier.padding(bottom = 20.dp), style = MaterialTheme.typography.headlineSmall)
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                SegmentedListItem(onClick = { choose(onPhoto) }, enabled = !choosing,
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = 3),
                    leadingContent = { AppIcon(R.drawable.ic_image) }, modifier = Modifier.fillMaxWidth()) { Text("图片或视频") }
                SegmentedListItem(onClick = { choose(onFile) }, enabled = !choosing,
                    shapes = ListItemDefaults.segmentedShapes(index = 1, count = 3),
                    leadingContent = { AppIcon(R.drawable.ic_file) }, modifier = Modifier.fillMaxWidth()) { Text("文档或文件") }
                SegmentedListItem(onClick = { choose(onLocation) }, enabled = !choosing,
                    shapes = ListItemDefaults.segmentedShapes(index = 2, count = 3),
                    leadingContent = { AppIcon(R.drawable.ic_location) }, modifier = Modifier.fillMaxWidth()) { Text("位置") }
            }
        }
    }
}

@Composable
private fun LocationEditDialog(
    initial: NoteLocation,
    onDismiss: () -> Unit,
    onConfirm: (NoteLocation) -> Unit
) {
    var name by remember { mutableStateOf(initial.placeholder) }
    var latText by remember { mutableStateOf(if (initial.latitude != 0.0) initial.latitude.toString() else "") }
    var lngText by remember { mutableStateOf(if (initial.longitude != 0.0) initial.longitude.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加位置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("地点名称或备注") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("纬度") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("经度") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull() ?: 0.0
                    val lng = lngText.toDoubleOrNull() ?: 0.0
                    val label = name.ifBlank { "%.4f, %.4f".format(java.util.Locale.US, lat, lng) }
                    onConfirm(NoteLocation(label, lat, lng))
                },
                enabled = name.isNotBlank() || (latText.toDoubleOrNull() != null && lngText.toDoubleOrNull() != null)
            ) {
                Text("添加")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

@Composable
private fun EditorLocationChip(
    location: NoteLocation,
    onOpen: (NoteLocation) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpen(location) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(R.drawable.ic_location, "位置")
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = location.placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                AppIcon(R.drawable.ic_close, "移除位置")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublicShareSheet(
    visibility: NoteVisibility,
    inSpace: Boolean,
    publicUrl: String?,
    onDismiss: () -> Unit,
    onSelectVisibility: (NoteVisibility) -> Unit,
) {
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val context = LocalContext.current
    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? ClipboardManager
    var copied by remember { mutableStateOf(false) }
    val isPublic = visibility == NoteVisibility.PUBLIC

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "分享与可见性",
                style = MaterialTheme.typography.titleLarge
            )

            if (inSpace) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AppIcon(R.drawable.ic_filter)
                    Spacer(Modifier.width(16.dp))
                    Text(
                        "仅空间成员可见",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = visibility == NoteVisibility.SPACE,
                        onCheckedChange = { enable ->
                            onSelectVisibility(if (enable) NoteVisibility.SPACE else NoteVisibility.PRIVATE)
                        }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppIcon(R.drawable.ic_public)
                Spacer(Modifier.width(16.dp))
                Text(
                    "公开链接",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = isPublic,
                    onCheckedChange = { enable ->
                        onSelectVisibility(if (enable) NoteVisibility.PUBLIC else NoteVisibility.PRIVATE)
                    }
                )
            }

            AnimatedVisibility(
                visible = isPublic,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (publicUrl != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("笔记链接", publicUrl))
                                    copied = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = publicUrl,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (copied) "已复制" else "复制",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, publicUrl)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "分享链接"))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("分享链接…")
                        }
                    }
                }
            }
        }
    }
}
