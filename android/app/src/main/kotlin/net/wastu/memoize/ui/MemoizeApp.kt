package net.wastu.memoize.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material3.FabPosition
import androidx.compose.material3.LoadingIndicator
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.toShape
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import net.wastu.memoize.OpenRequest
import net.wastu.memoize.R
import net.wastu.memoize.data.AttachmentFilter
import net.wastu.memoize.data.LiteralSearch
import net.wastu.memoize.data.NoteFilter
import net.wastu.memoize.data.NoteSort
import net.wastu.memoize.data.NoteResult
import net.wastu.memoize.data.NoteSpace
import net.wastu.memoize.data.NoteState
import net.wastu.memoize.data.NoteVisibility
import net.wastu.memoize.data.SpaceFilter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import net.wastu.memoize.data.Note
import net.wastu.memoize.data.EditSnapshot
import net.wastu.memoize.data.NoteAttachment
import net.wastu.memoize.data.NotePreview
import net.wastu.memoize.data.NoteRepository
import net.wastu.memoize.data.TextMatch
import net.wastu.memoize.sync.LinkTitleFetcher
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoizeApp(graph: AppGraph, requests: StateFlow<OpenRequest>) {
    var ready by remember(graph) { mutableStateOf(false) }
    LaunchedEffect(graph) {
        graph.awaitRepository(); ready = true
    }
    if (!ready) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val notes by graph.repository.collectAsStateWithLifecycle()
    val syncStatus by (graph.connection?.status ?: remember { MutableStateFlow(SyncStatus()) }).collectAsStateWithLifecycle()
    val syncSettings by (graph.connection?.settings ?: remember { MutableStateFlow(ConnectionSettings()) }).collectAsStateWithLifecycle()
    var manualRefreshing by remember { mutableStateOf(false) }
    val isRefreshing = manualRefreshing
    var previewImage by remember { mutableStateOf<NoteAttachment?>(null) }
    val request by requests.collectAsStateWithLifecycle()
    var consumedRequest by rememberSaveable { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    val queryState = rememberTextFieldState()
    val query by remember { derivedStateOf { queryState.text.toString() } }
    var searching by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable(notes.account) { mutableStateOf<String?>(null) }
    var editorKey by rememberSaveable(notes.account) { mutableStateOf<String?>(null) }
    var selection by rememberSaveable(notes.account) { mutableStateOf(emptyList<String>()) }
    var selecting by rememberSaveable(notes.account) { mutableStateOf(false) }
    var batchBusy by remember { mutableStateOf(false) }
    var focusEditor by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var showRecovery by rememberSaveable { mutableStateOf(false) }
    var filters by remember { mutableStateOf(false) }
    var tag by rememberSaveable { mutableStateOf<String?>(null) }
    var viewName by rememberSaveable { mutableStateOf<String?>(null) }
    var spaceMode by rememberSaveable { mutableStateOf("ALL") }
    var spaceName by rememberSaveable { mutableStateOf<String?>(null) }
    var attachmentType by rememberSaveable { mutableStateOf(AttachmentFilter.ANY.name) }
    var lifecycle by rememberSaveable { mutableStateOf(NoteState.NORMAL.name) }
    var sortOrder by rememberSaveable { mutableStateOf(NoteSort.NEWEST.name) }
    val spaceFilter = when {
        spaceMode == "UNASSIGNED" -> SpaceFilter.Unassigned
        spaceMode == "SPACE" && !spaceName.isNullOrBlank() -> SpaceFilter.Space(spaceName!!)
        else -> SpaceFilter.All
    }
    val applySpaceFilter: (SpaceFilter) -> Unit = { next ->
        when (next) {
            SpaceFilter.All -> { spaceMode = "ALL"; spaceName = null }
            SpaceFilter.Unassigned -> { spaceMode = "UNASSIGNED"; spaceName = null }
            is SpaceFilter.Space -> { spaceMode = "SPACE"; spaceName = next.name }
        }
    }
    val spaces by remember(notes) { notes.observeSpaces() }.collectAsStateWithLifecycle(emptyList())
    val spaceMap = remember(spaces) { spaces.associateBy { it.name } }
    val views by remember(notes) { notes.observeViews() }.collectAsStateWithLifecycle(emptyList())
    val viewMap = remember(views) { views.associateBy { it.name } }
    val context = LocalContext.current
    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { runCatching { graph.connection?.sync(force = true) } }
        }
    }
    LaunchedEffect(syncSettings.connected) {
        if (syncSettings.connected && requiresLocalNetworkPermission(context)) {
            localNetworkPermissionLauncher.launch(LOCAL_NETWORK_PERMISSION)
        }
    }
    val listState = rememberLazyStaggeredGridState()
    var expandedCreateButton by remember { mutableStateOf(true) }
    val createButtonScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (available.y < -1f) expandedCreateButton = false
                    else if (available.y > 1f) expandedCreateButton = true
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(listState.canScrollBackward) {
        if (!listState.canScrollBackward) expandedCreateButton = true
    }
    val snackbar = remember { SnackbarHostState() }
    val keyboard = LocalSoftwareKeyboardController.current
    val activityFocus = LocalFocusManager.current
    val filter = NoteFilter(
        query = query,
        tag = tag,
        attachments = AttachmentFilter.valueOf(attachmentType),
        state = NoteState.valueOf(lifecycle),
        sort = NoteSort.valueOf(sortOrder),
        space = spaceFilter,
        view = viewName,
    )
    val resultFlow: kotlinx.coroutines.flow.Flow<List<NoteResult>?> = remember(notes, filter) { notes.observe(filter) }
    val loadedResults by resultFlow.collectAsStateWithLifecycle(null)
    val results = loadedResults.orEmpty()
    LaunchedEffect(selecting) {
        if (selecting) { activityFocus.clearFocus(); keyboard?.hide() }
    }
    LaunchedEffect(loadedResults) {
        if (loadedResults != null && selection.isNotEmpty()) {
            val present = results.map { it.note.id }.toSet()
            selection = selection.filter { it in present }
            if (selection.isEmpty()) selecting = false
        }
    }
    var previousFilter by remember { mutableStateOf(filter) }

    LaunchedEffect(filter) {
        if (previousFilter != filter) {
            if (previousFilter.copy(sort = filter.sort) != filter) {
                selection = emptyList(); selecting = false
            }
            previousFilter = filter
            listState.scrollToItem(0)
        }
    }

    LaunchedEffect(request.identity, notes.account) {
        if (consumedRequest == request.identity) return@LaunchedEffect
        consumedRequest = request.identity
        val requestedNoteId = request.noteId
        val requestedTag = request.tag
        try {
            if (request.shareEmpty) {
                snackbar.showSnackbar("未检测到可保存的分享内容")
            } else if (request.sharedText != null || request.sharedUris.isNotEmpty()) {
                selecting = false; selection = emptyList()
                val targetSpace = (filter.space as? SpaceFilter.Space)?.name
                val created = notes.create(space = targetSpace)
                val initialText = request.sharedText
                val draft = if (!initialText.isNullOrBlank()) {
                    notes.saveEdit(
                        created.id,
                        EditSnapshot(
                            content = initialText,
                            selectionStart = initialText.length,
                            selectionEnd = initialText.length,
                            scroll = 0,
                        ),
                    )
                } else {
                    created
                }
                val sharedUris = request.sharedUris
                if (sharedUris.isNotEmpty()) {
                    graph.setNoteImporting(draft.id, "正在导入分享文件 (1/${sharedUris.size})…")
                }
                searching = false
                selectedId = draft.id
                editorKey = draft.id
                focusEditor = false
                settings = false
                if (sharedUris.isNotEmpty()) {
                    val targetRepository = notes
                    graph.scope.launch {
                        var imported = 0
                        var firstError: String? = null
                        try {
                            val attachmentService = requireNotNull(graph.attachments) { "附件功能不可用" }
                            sharedUris.forEachIndexed { index, uri ->
                                graph.setNoteImporting(draft.id, "正在导入分享文件 (${index + 1}/${sharedUris.size})…")
                                try {
                                    attachmentService.import(targetRepository, draft.id, uri)
                                    imported++
                                } catch (e: Exception) {
                                    if (e is kotlinx.coroutines.CancellationException) throw e
                                    if (firstError == null) firstError = e.message ?: "无法读取文件"
                                }
                            }
                        } catch (e: Exception) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                            if (firstError == null) firstError = e.message ?: "无法导入分享的文件"
                        } finally {
                            graph.setNoteImporting(draft.id, null)
                        }
                        val failed = sharedUris.size - imported
                        when {
                            imported == 0 && failed > 0 ->
                                snackbar.showSnackbar(firstError ?: "无法导入分享的文件")
                            failed > 0 ->
                                snackbar.showSnackbar("已导入 $imported 个文件，$failed 个导入失败${firstError?.let { "：$it" } ?: ""}")
                            sharedUris.size > 1 ->
                                snackbar.showSnackbar("已导入 ${sharedUris.size} 个文件")
                        }
                    }
                }
            } else if (request.create) {
                selecting = false; selection = emptyList()
                val targetSpace = (filter.space as? SpaceFilter.Space)?.name
                val draft = if (!requestedTag.isNullOrBlank()) {
                    val created = notes.create(space = targetSpace)
                    val initialContent = "#$requestedTag "
                    notes.saveEdit(created.id, EditSnapshot(
                        content = initialContent,
                        selectionStart = initialContent.length,
                        selectionEnd = initialContent.length,
                        scroll = 0
                    ))
                } else {
                    notes.create(space = targetSpace)
                }
                searching = false
                selectedId = draft.id
                editorKey = draft.id
                focusEditor = true
                settings = false
            } else if (requestedNoteId != null) {
                selecting = false; selection = emptyList()
                if (notes.get(requestedNoteId) != null) {
                    searching = false
                    if (selectedId != requestedNoteId) editorKey = requestedNoteId
                    selectedId = requestedNoteId
                    focusEditor = false
                    settings = false
                } else snackbar.showSnackbar("当前账号下无法打开此笔记")
            } else if (!requestedTag.isNullOrBlank()) {
                selecting = false; selection = emptyList()
                selectedId = null
                tag = requestedTag
                searching = false
                focusEditor = false
                settings = false
            }
        } catch (exception: Exception) {
            if (exception is kotlinx.coroutines.CancellationException) throw exception
            snackbar.showSnackbar(exception.message ?: "无法打开此笔记")
        }
    }

    val screen = AppScreen(selectedId, editorKey, settings)
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = screen,
        contentKey = { it.kind },
        transitionSpec = {
            // Material shared-axis Z: the opened screen grows in over the list and shrinks back out on close.
            val forward = targetState.kind.ordinal > initialState.kind.ordinal
            val spatial = motion.defaultSpatialSpec<Float>()
            val effects = motion.defaultEffectsSpec<Float>()
            if (forward) (fadeIn(effects) + scaleIn(spatial, initialScale = 0.92f)) togetherWith
                (fadeOut(motion.fastEffectsSpec()) + scaleOut(spatial, targetScale = 1.04f))
            else ((fadeIn(effects) + scaleIn(spatial, initialScale = 1.04f)) togetherWith
                (fadeOut(motion.fastEffectsSpec()) + scaleOut(spatial, targetScale = 0.92f)))
                .apply { targetContentZIndex = -1f }
        },
        label = "screen",
    ) { shown ->
    when {
        shown.noteId != null -> NoteEditor(graph, notes, shown.noteId, query, focusEditor,
            sessionKey = shown.editorKey ?: shown.noteId,
            onReplace = { replacement -> selectedId = replacement
                scope.launch { snackbar.showSnackbar("服务器已删除原笔记，你的修改已另存为新的私密笔记。") } },
            snackbar = snackbar, onClose = { selectedId = null; editorKey = null; focusEditor = false })
        shown.settings -> SettingsScreen(graph, snackbar, onClose = { settings = false })
        else -> {
            var listMenu by remember { mutableStateOf(false) }
            var spaceMenu by remember { mutableStateOf(false) }
            var listRootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
            var activeCardLink by remember { mutableStateOf<CardLinkTap?>(null) }
            var editingCardLink by remember { mutableStateOf<CardLinkEdit?>(null) }
            fun exitSelection() { selection = emptyList(); selecting = false }
            fun toggle(noteId: String) {
                if (batchBusy) return
                selection = if (noteId in selection) selection - noteId else selection + noteId
                if (selection.isEmpty()) selecting = false
            }
            fun beginSelection(result: NoteResult? = null) {
                if (batchBusy) return
                activityFocus.clearFocus(); keyboard?.hide()
                searching = false
                if (result != null && result.note.id !in selection) selection += result.note.id
                selecting = true
            }
            fun changeSelection(delete: Boolean) {
                if (batchBusy || selection.isEmpty()) return
                val ids = selection.toSet()
                val repository = notes
                val archived = filter.state == NoteState.ARCHIVED
                batchBusy = true
                scope.launch {
                    try {
                        if (delete) {
                            val deadline = repository.markDeleted(ids)
                            exitSelection(); batchBusy = false
                            showUndoUntil(snackbar, "已删除 ${ids.size} 条笔记", deadline,
                                onUndo = { repository.undoDelete(ids, deadline) })
                        } else {
                            repository.setState(ids, if (archived) NoteState.NORMAL else NoteState.ARCHIVED)
                            exitSelection(); batchBusy = false
                            snackbar.showSnackbar(if (archived) "已取消归档 ${ids.size} 条笔记" else "已归档 ${ids.size} 条笔记")
                        }
                    } catch (exception: Exception) {
                        if (exception is kotlinx.coroutines.CancellationException) throw exception
                        batchBusy = false
                        snackbar.showSnackbar(exception.message ?: "无法更新所选笔记")
                    } finally { batchBusy = false }
                }
            }
            fun shareSelection() {
                if (batchBusy || selection.isEmpty()) return
                val repository = notes
                val ids = results.filter { it.note.id in selection }.map { it.note.id }
                batchBusy = true
                scope.launch {
                    try {
                        val selected = ids.map { requireNotNull(repository.get(it)) { "所选笔记已不可用。" } }
                        exitSelection(); batchBusy = false
                        shareSelectedNotes(context, selected)
                    } catch (exception: Exception) {
                        if (exception is kotlinx.coroutines.CancellationException) throw exception
                        snackbar.showSnackbar(exception.message ?: "无法分享所选笔记")
                    } finally { batchBusy = false }
                }
            }
            val selectedNotes = results.filter { it.note.id in selection }
            val allPinned = selectedNotes.isNotEmpty() && selectedNotes.all { it.note.pinned }
            fun toggleSelectionPin() {
                if (batchBusy || selection.isEmpty()) return
                val ids = selection.toSet()
                val repository = notes
                val targetPinned = !allPinned
                batchBusy = true
                scope.launch {
                    try {
                        for (id in ids) {
                            repository.setPinned(id, targetPinned)
                        }
                        exitSelection(); batchBusy = false
                        snackbar.showSnackbar(if (targetPinned) "已置顶 ${ids.size} 条笔记" else "已取消置顶 ${ids.size} 条笔记")
                    } catch (exception: Exception) {
                        if (exception is kotlinx.coroutines.CancellationException) throw exception
                        snackbar.showSnackbar(exception.message ?: "无法更新置顶状态")
                    } finally {
                        batchBusy = false
                    }
                }
            }
            BackHandler(selecting) { if (!batchBusy) exitSelection() }
            BackHandler(searching && !selecting) {
                activityFocus.clearFocus()
                keyboard?.hide()
                searching = false
            }
            val open: (NoteResult) -> Unit = { result ->
                if (selecting) toggle(result.note.id) else {
                    activityFocus.clearFocus()
                    keyboard?.hide()
                    searching = false
                    selectedId = result.note.id
                    editorKey = result.note.id
                    focusEditor = false
                }
            }
            val clearSearch: () -> Unit = { queryState.edit { replace(0, length, "") } }
            val chips: @Composable () -> Unit = {
                val activeViewTitle = viewName?.let { key -> viewMap[key]?.title ?: key.substringAfterLast('/') }
                FilterChips(
                    query = if (searching) "" else query,
                    tag = tag,
                    viewTitle = activeViewTitle,
                    attachments = AttachmentFilter.valueOf(attachmentType),
                    state = NoteState.valueOf(lifecycle),
                    onClearQuery = clearSearch,
                    onClearTag = { tag = null },
                    onClearView = { viewName = null },
                    onClearAttachments = { attachmentType = AttachmentFilter.ANY.name },
                    onClearState = { lifecycle = NoteState.NORMAL.name },
                )
            }
            val reconnect: () -> Unit = {
                activityFocus.clearFocus(); keyboard?.hide()
                searching = false
                settings = true
            }
            val resetFilters: () -> Unit = {
                tag = null; viewName = null; attachmentType = AttachmentFilter.ANY.name; lifecycle = NoteState.NORMAL.name
            }
            Box(Modifier.fillMaxSize().onGloballyPositioned { listRootCoords = it }) {
            Scaffold(
                modifier = Modifier.fillMaxSize().nestedScroll(createButtonScroll),
                topBar = {
                    when {
                        selecting -> NoteSelectionBar(selection.size, batchBusy, onClose = ::exitSelection,
                            onSelectAll = { selection = results.map { it.note.id } })
                        searching -> SearchTopBar(
                            queryState = queryState,
                            hasActiveFilters = hasSecondaryFilterChips(filter) || filter.sort != NoteSort.NEWEST,
                            onClose = {
                                activityFocus.clearFocus()
                                keyboard?.hide()
                                searching = false
                            },
                            onClear = clearSearch,
                            onFilters = {
                                activityFocus.clearFocus()
                                keyboard?.hide()
                                filters = true
                            },
                        )
                        else -> MainTopBar(
                            spaces = spaces,
                            spaceMap = spaceMap,
                            selectedSpace = spaceFilter,
                            syncStatus = syncStatus,
                            spaceMenuExpanded = spaceMenu,
                            onSpaceMenuChange = { spaceMenu = it },
                            onSelectSpace = applySpaceFilter,
                            onReconnect = reconnect,
                            onSearch = { searching = true },
                            hasActiveFilters = hasSecondaryFilterChips(filter) || filter.sort != NoteSort.NEWEST,
                            onFilters = { filters = true },
                            moreMenuExpanded = listMenu,
                            onMoreMenuChange = { listMenu = it },
                            onSelectNotes = { listMenu = false; beginSelection() },
                            onRecovery = { listMenu = false; showRecovery = true },
                            onSettings = { listMenu = false; settings = true },
                        )
                    }
                },
                snackbarHost = { SnackbarHost(snackbar) },
                floatingActionButtonPosition = if (selecting) FabPosition.Center else FabPosition.End,
                floatingActionButton = {
                    if (selecting) NoteSelectionToolbar(
                        count = selection.size,
                        busy = batchBusy,
                        archived = filter.state == NoteState.ARCHIVED,
                        pinned = allPinned,
                        onArchive = { changeSelection(false) },
                        onDelete = { changeSelection(true) },
                        onShare = ::shareSelection,
                        onClear = ::exitSelection,
                        onFilters = { filters = true },
                        onTogglePin = ::toggleSelectionPin
                    )
                    else ExtendedFloatingActionButton(onClick = {
                        scope.launch {
                            try {
                                val targetSpace = (filter.space as? SpaceFilter.Space)?.name
                                val draft = notes.create(space = targetSpace)
                                selectedId = draft.id
                                editorKey = draft.id
                                focusEditor = true
                            } catch (exception: Exception) {
                                if (exception is kotlinx.coroutines.CancellationException) throw exception
                                snackbar.showSnackbar(exception.message ?: "无法创建笔记")
                            }
                        }
                    }, icon = { AppIcon(R.drawable.ic_add) }, text = { Text("新建笔记") },
                        expanded = expandedCreateButton,
                        modifier = Modifier.semantics { contentDescription = "新建笔记" })
                },
            ) { padding ->
                NotesList(
                    results = results,
                    filter = filter,
                    listState = listState,
                    padding = padding,
                    onOpen = open,
                    onClearSearch = clearSearch,
                    onResetFilters = resetFilters,
                    onResetSpace = { applySpaceFilter(SpaceFilter.All) },
                    chips = chips,
                    spaceMap = spaceMap,
                    selection = selection.toSet(),
                    selecting = selecting,
                    enabled = !batchBusy,
                    onSelect = ::beginSelection,
                    prefix = { if (syncStatus.needsAuthentication && !selecting) TextButton(onClick = reconnect) { Text("重新连接") } },
                    repository = notes,
                    server = syncSettings.server,
                    onImageClick = { previewImage = it },
                    onFileClick = { file ->
                        scope.launch {
                            try { requireNotNull(graph.attachments) { "附件功能不可用" }.open(context, notes, file) }
                            catch (e: Exception) { snackbar.showSnackbar(e.message ?: "无法打开文件") }
                        }
                    },
                    onTagClick = { tag = if (tag == it) null else it },
                    onLinkClick = { note, tap -> activeCardLink = CardLinkTap(note, tap) },
                    isRefreshing = isRefreshing,
                    loading = loadedResults == null,
                    onRefresh = {
                        scope.launch {
                            manualRefreshing = true
                            try { graph.connection?.sync(force = true) } finally { manualRefreshing = false }
                        }
                    }
                )
            }
            MediaLightboxDialog(
                attachment = previewImage,
                repository = notes,
                server = syncSettings.server,
                onDismiss = { previewImage = null }
            )
            activeCardLink?.let { cardTap ->
                val rootOffset = listRootCoords?.positionInWindow() ?: Offset.Zero
                val anchorX = (cardTap.tap.windowX - rootOffset.x).roundToInt().coerceAtLeast(0)
                val anchorY = (cardTap.tap.windowY - rootOffset.y).roundToInt().coerceAtLeast(0)
                Box(Modifier.offset { IntOffset(anchorX, anchorY) }.size(0.dp)) {
                    LinkActionMenu(
                        expanded = true,
                        onDismiss = { activeCardLink = null },
                        onEdit = { editingCardLink = CardLinkEdit(cardTap.note, cardTap.tap.hit) },
                        onRefreshTitle = {
                            val targetNote = cardTap.note
                            val hit = cardTap.tap.hit
                            scope.launch {
                                val title = LinkTitleFetcher.fetch(hit.url)
                                if (title != null) {
                                    val saved = replaceCardLink(notes, targetNote.id, targetNote.content, hit, formatMarkdownLink(title, hit.url))
                                    snackbar.showSnackbar(if (saved) "已更新链接标题" else "笔记内容已变更，请重试")
                                } else {
                                    snackbar.showSnackbar("未能获取网页标题")
                                }
                            }
                        },
                        onOpenBrowser = { openUrlInBrowser(context, cardTap.tap.hit.url) },
                    )
                }
            }
            editingCardLink?.let { editTarget ->
                LinkEditDialog(
                    initialTitle = editTarget.hit.title.orEmpty(),
                    initialUrl = editTarget.hit.url,
                    onDismiss = { editingCardLink = null },
                    onSave = { newTitle, newUrl ->
                        editingCardLink = null
                        val replacement = formatMarkdownLink(newTitle, newUrl)
                        scope.launch {
                            val saved = replaceCardLink(notes, editTarget.note.id, editTarget.note.content, editTarget.hit, replacement)
                            if (!saved) snackbar.showSnackbar("笔记内容已变更，请重试")
                        }
                    },
                )
            }
            }
        }
    }
    }
    if (filters) FilterSheet(notes, filter, onDismiss = { filters = false }, onChange = {
        tag = it.tag; viewName = it.view; attachmentType = it.attachments.name; lifecycle = it.state.name; sortOrder = it.sort.name
    })
    if (showRecovery) {
        RecoveryBrowser(
            notes = notes,
            onDismiss = { showRecovery = false },
            onRestore = { version ->
                val restored = notes.restoreRecovery(version.noteId, version.id)
                showRecovery = false
                selectedId = restored.id
                editorKey = restored.id
                focusEditor = false
                scope.launch { snackbar.showSnackbar("已恢复该版本") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTopBar(
    spaces: List<NoteSpace>,
    spaceMap: Map<String, NoteSpace>,
    selectedSpace: SpaceFilter,
    syncStatus: SyncStatus,
    spaceMenuExpanded: Boolean,
    onSpaceMenuChange: (Boolean) -> Unit,
    onSelectSpace: (SpaceFilter) -> Unit,
    onReconnect: () -> Unit,
    onSearch: () -> Unit,
    hasActiveFilters: Boolean,
    onFilters: () -> Unit,
    moreMenuExpanded: Boolean,
    onMoreMenuChange: (Boolean) -> Unit,
    onSelectNotes: () -> Unit,
    onRecovery: () -> Unit,
    onSettings: () -> Unit,
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f, fill = false)) {
                    val spaceTitle = when (selectedSpace) {
                        SpaceFilter.All -> "全部空间"
                        SpaceFilter.Unassigned -> "无空间"
                        is SpaceFilter.Space -> spaceMap[selectedSpace.name]?.title ?: selectedSpace.name.removePrefix("spaces/")
                    }
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSpaceMenuChange(true) }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when (selectedSpace) {
                            SpaceFilter.All -> Icon(painterResource(R.drawable.ic_space_layers), null, Modifier.size(18.dp))
                            SpaceFilter.Unassigned -> Icon(painterResource(R.drawable.ic_space_inbox), null, Modifier.size(18.dp))
                            is SpaceFilter.Space -> SpaceGlyph(spaceMap[selectedSpace.name]?.icon.orEmpty(), size = 18.dp)
                        }
                        Text(
                            text = spaceTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_expand_more),
                            contentDescription = "选择空间",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = spaceMenuExpanded,
                        onDismissRequest = { onSpaceMenuChange(false) },
                        modifier = Modifier.widthIn(min = 200.dp, max = 280.dp),
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        DropdownMenuItem(
                            text = { Text("全部空间") },
                            leadingIcon = { AppIcon(R.drawable.ic_space_layers) },
                            trailingIcon = { if (selectedSpace == SpaceFilter.All) AppIcon(R.drawable.ic_check, "已选择") },
                            onClick = { onSpaceMenuChange(false); onSelectSpace(SpaceFilter.All) },
                        )
                        DropdownMenuItem(
                            text = { Text("无空间") },
                            leadingIcon = { AppIcon(R.drawable.ic_space_inbox) },
                            trailingIcon = { if (selectedSpace == SpaceFilter.Unassigned) AppIcon(R.drawable.ic_check, "已选择") },
                            onClick = { onSpaceMenuChange(false); onSelectSpace(SpaceFilter.Unassigned) },
                        )
                        for (space in spaces) {
                            val target = SpaceFilter.Space(space.name)
                            DropdownMenuItem(
                                text = { Text(space.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                leadingIcon = { SpaceGlyph(space.icon, size = 20.dp) },
                                trailingIcon = { if (selectedSpace == target) AppIcon(R.drawable.ic_check, "已选择") },
                                onClick = { onSpaceMenuChange(false); onSelectSpace(target) },
                            )
                        }
                    }
                }
                val statusLabel = if (syncStatus.online) "在线" else "离线"
                val dotColor = when {
                    syncStatus.needsAuthentication -> MaterialTheme.colorScheme.error
                    syncStatus.online -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outline
                }
                val labelColor = if (syncStatus.needsAuthentication) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .then(if (syncStatus.needsAuthentication) Modifier.clickable(onClick = onReconnect) else Modifier)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(Modifier.size(6.dp).background(dotColor, CircleShape))
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor,
                        maxLines = 1,
                    )
                }
            }
        },
        actions = {
            IconAction(R.drawable.ic_search, "查询", action = onSearch)
            Box {
                IconAction(R.drawable.ic_filter, "排序与筛选", action = onFilters)
                if (hasActiveFilters) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
            Box {
                IconAction(R.drawable.ic_more, "更多选项") { onMoreMenuChange(true) }
                DropdownMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { onMoreMenuChange(false) },
                    modifier = Modifier.widthIn(min = 200.dp, max = 280.dp),
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    DropdownMenuItem(
                        text = { Text("多选笔记") },
                        leadingIcon = { AppIcon(R.drawable.ic_checklist) },
                        onClick = onSelectNotes,
                    )
                    DropdownMenuItem(
                        text = { Text("恢复版本") },
                        leadingIcon = { AppIcon(R.drawable.ic_history) },
                        onClick = onRecovery,
                    )
                    DropdownMenuItem(
                        text = { Text("设置") },
                        leadingIcon = { AppIcon(R.drawable.ic_settings) },
                        onClick = onSettings,
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(
    queryState: TextFieldState,
    hasActiveFilters: Boolean,
    onClose: () -> Unit,
    onClear: () -> Unit,
    onFilters: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
        ),
        navigationIcon = { IconAction(R.drawable.ic_back, "关闭查询", action = onClose) },
        title = {
            Box(
                modifier = Modifier.fillMaxWidth().padding(end = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                BasicTextField(
                    state = queryState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("notes-search")
                        .semantics { testTagsAsResourceId = true },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onClose() },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorator = { inner ->
                        if (queryState.text.isEmpty()) {
                            Text(
                                "搜索笔记",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    },
                )
            }
        },
        actions = {
            if (queryState.text.isNotEmpty()) {
                IconAction(R.drawable.ic_close, "清除搜索", action = onClear)
            }
            Box {
                IconAction(R.drawable.ic_filter, "排序与筛选", action = onFilters)
                if (hasActiveFilters) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(7.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                    )
                }
            }
        },
    )
}

@Composable
private fun FilterChips(
    query: String,
    tag: String?,
    viewTitle: String?,
    attachments: AttachmentFilter,
    state: NoteState,
    onClearQuery: () -> Unit,
    onClearTag: () -> Unit,
    onClearView: () -> Unit,
    onClearAttachments: () -> Unit,
    onClearState: () -> Unit,
) {
    if (query.isEmpty() && tag == null && viewTitle == null && attachments == AttachmentFilter.ANY && state == NoteState.NORMAL) return
    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (query.isNotEmpty()) item { CompactFilterChip("搜索：$query", "清除搜索", onClearQuery) }
        tag?.let { item { CompactFilterChip("#$tag", "清除标签筛选", onClearTag) } }
        viewTitle?.let { item { CompactFilterChip("视图：$it", "清除视图筛选", onClearView) } }
        if (attachments != AttachmentFilter.ANY) item {
            CompactFilterChip(if (attachments == AttachmentFilter.IMAGES) "图片" else "文件", "清除附件筛选", onClearAttachments)
        }
        if (state == NoteState.ARCHIVED) item { CompactFilterChip("已归档", "显示正常笔记", onClearState) }
    }
}

@Composable
private fun CompactFilterChip(label: String, removeDescription: String, onClear: () -> Unit) {
    InputChip(
        selected = true,
        onClick = onClear,
        shape = CircleShape,
        border = null,
        colors = InputChipDefaults.inputChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
            selectedTrailingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        trailingIcon = { Icon(painterResource(R.drawable.ic_close), removeDescription, Modifier.size(16.dp)) },
        modifier = Modifier.minimumInteractiveComponentSize(),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NotesList(
    results: List<NoteResult>,
    filter: NoteFilter,
    listState: LazyStaggeredGridState,
    padding: PaddingValues,
    onOpen: (NoteResult) -> Unit,
    onClearSearch: () -> Unit,
    onResetFilters: () -> Unit,
    onResetSpace: () -> Unit,
    chips: @Composable () -> Unit,
    spaceMap: Map<String, NoteSpace>,
    selection: Set<String>,
    selecting: Boolean,
    enabled: Boolean,
    onSelect: (NoteResult) -> Unit,
    prefix: (@Composable () -> Unit)? = null,
    repository: NoteRepository,
    server: String?,
    onImageClick: (NoteAttachment) -> Unit,
    onFileClick: (NoteAttachment) -> Unit,
    onTagClick: (String) -> Unit,
    onLinkClick: (NotePreview, LinkTapInfo) -> Unit,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    loading: Boolean = false,
) {
    val taskScope = rememberCoroutineScope()
    val query = filter.query
    val filtered = hasSecondaryFilterChips(filter)
    val spaceFiltered = filter.space != SpaceFilter.All

    val refreshState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
        state = refreshState,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(refreshState, isRefreshing,
                Modifier.align(Alignment.TopCenter).padding(top = padding.calculateTopPadding()))
        }
    ) {
        // Opening the encrypted store can take a moment; do not claim the list is empty before it answers.
        if (results.isEmpty() && loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                LoadingIndicator(Modifier.semantics { contentDescription = "正在加载笔记" })
            }
            return@PullToRefreshBox
        }
        if (results.isEmpty()) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                val compactSearch = query.isNotEmpty() && maxHeight < 48.dp
                Column(Modifier.fillMaxSize().testTag("notes-empty").semantics { testTagsAsResourceId = true }
                    .verticalScroll(rememberScrollState())) {
                    if (compactSearch) {
                        Text("无匹配结果", Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        prefix?.invoke()
                        chips()
                        Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp).padding(bottom = 88.dp),
                            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(shape = MaterialShapes.Cookie9Sided.toShape(), color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                                Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                                    Icon(painterResource(if (query.isNotEmpty()) R.drawable.ic_search else R.drawable.ic_file), null, Modifier.size(40.dp))
                                }
                            }
                            Text(when { query.isNotEmpty() -> "未找到匹配的笔记"; filtered || spaceFiltered -> "没有符合筛选条件的笔记"; else -> "暂无笔记" },
                                modifier = Modifier.padding(top = 20.dp), style = MaterialTheme.typography.headlineSmall)
                            Text(when { query.isNotEmpty() -> "试试换个关键词搜索。"; filtered -> "可调整或重置当前筛选条件。"; spaceFiltered -> "该空间下暂无笔记，可切换到全部空间或新建笔记。"; else -> "点击右下角“新建笔记”开始记录。" },
                                Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (query.isNotEmpty()) TextButton(onClick = onClearSearch) { Text("清除搜索") }
                            else if (filtered) TextButton(onClick = onResetFilters) { Text("重置筛选") }
                            else if (spaceFiltered) TextButton(onClick = onResetSpace) { Text("查看全部空间") }
                        }
                    }
                }
            }
            return@PullToRefreshBox
        }

        val direction = LocalLayoutDirection.current
        val fontScale = LocalDensity.current.fontScale
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = maxWidth.value - padding.calculateLeftPadding(direction).value - padding.calculateRightPadding(direction).value
            val columns = autoNoteGridColumns(width, fontScale)
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                modifier = Modifier.fillMaxSize().testTag("notes-grid")
                    .semantics { testTagsAsResourceId = true; stateDescription = "$columns 列" }.consumeWindowInsets(padding),
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp,
                contentPadding = PaddingValues(
                    start = padding.calculateLeftPadding(direction) + 16.dp, end = padding.calculateRightPadding(direction) + 16.dp,
                    top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 104.dp
                )
            ) {
                prefix?.let { action -> item(key = "notes-actions", span = StaggeredGridItemSpan.FullLine) { action() } }
                if (query.isNotEmpty() || filtered) item(key = "active-filters", span = StaggeredGridItemSpan.FullLine) { chips() }
                if (query.isNotEmpty() || filtered || spaceFiltered) item(key = "notes-context", span = StaggeredGridItemSpan.FullLine) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(when { query.isNotEmpty() -> "搜索结果"; filter.state == NoteState.ARCHIVED -> "已归档笔记"; else -> "筛选结果" },
                            Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(results.size.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                val sectioned = query.isEmpty() && results.first().note.pinned && results.any { !it.note.pinned }
                if (sectioned) item(key = "section-pinned", span = StaggeredGridItemSpan.FullLine) { SectionHeader("置顶") }
                val firstUnpinned = results.indexOfFirst { !it.note.pinned }
                results.forEachIndexed { index, result ->
                if (sectioned && index == firstUnpinned) item(key = "section-notes", span = StaggeredGridItemSpan.FullLine) { SectionHeader("笔记") }
                item(key = "note:${result.note.id}") {
                    val note = result.note
                    val checked = note.id in selection
                    // Selected cards morph to rounder corners and a tonal fill with expressive springs.
                    val corner by animateDpAsState(if (checked) 32.dp else 20.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "corner")
                    val container by animateColorAsState(
                        if (checked) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.motionScheme.fastEffectsSpec(), label = "container")
                    Card(
                        shape = RoundedCornerShape(corner),
                        colors = CardDefaults.cardColors(containerColor = container),
                        modifier = Modifier.fillMaxWidth().testTag("note-${note.id}")
                            .combinedClickable(
                                enabled = enabled,
                                role = Role.Button,
                                onClick = { onOpen(result) },
                                onLongClickLabel = "选择笔记",
                                onLongClick = { onSelect(result) }
                            )
                            .semantics {
                                selected = checked
                                if (selecting) stateDescription = if (checked) "已选中" else "未选中"
                            }
                            .semantics {
                                if (query.isNotEmpty()) contentDescription = "${note.title}，共 ${result.matches.size} 处匹配 $query"
                            }
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    val pinLabel = note.pinned && !sectioned
                                    val spaceInfo = note.space?.let { spaceMap[it] }
                                    val spaceTitle = spaceInfo?.title ?: note.space?.removePrefix("spaces/")
                                    val showHeader = pinLabel || note.visibility == NoteVisibility.PUBLIC || spaceTitle != null
                                    if (showHeader) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        ) {
                                            if (pinLabel) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_pin),
                                                        contentDescription = "已置顶",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        "置顶",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                            if (spaceTitle != null) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                    ) {
                                                        SpaceGlyph(
                                                            icon = spaceInfo?.icon.orEmpty(),
                                                            size = 12.dp,
                                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            text = spaceTitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                            if (note.visibility == NoteVisibility.PUBLIC) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(R.drawable.ic_public),
                                                            contentDescription = "公开笔记",
                                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                            modifier = Modifier.size(11.dp)
                                                        )
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(
                                                            "公开",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    val previewContent = if (query.isEmpty()) previewCardContent(note.content, note.tags.isNotEmpty()) else result.excerpt
                                    val previewMatches = if (query.isEmpty()) emptyList() else result.excerptMatches
                                    val sourceOffset = if (query.isEmpty()) note.content.indexOf(previewContent).coerceAtLeast(0) else result.excerptOffset
                                    if (previewContent.isNotBlank()) {
                                        Box(Modifier.fillMaxWidth().clipToBounds()) {
                                            MarkdownPreviewText(
                                                previewContent,
                                                previewMatches,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 8,
                                                fullSource = note.content,
                                                sourceOffset = sourceOffset,
                                                onToggleTask = if (selecting || !enabled || query.isNotEmpty()) null else { edit ->
                                                    taskScope.launch {
                                                        try {
                                                            val current = repository.get(note.id) ?: return@launch
                                                            if (current.content != note.content) return@launch
                                                            val content = current.content.replaceRange(edit.range.min, edit.range.max, edit.replacement)
                                                            repository.saveEdit(note.id, EditSnapshot(content, current.selectionStart,
                                                                current.selectionEnd, current.scroll))
                                                        } catch (_: Exception) {}
                                                    }
                                                },
                                                onLinkClick = if (selecting || !enabled) null else { tap ->
                                                    val adjusted = tap.hit.copy(
                                                        range = TextMatch(sourceOffset + tap.hit.range.start, sourceOffset + tap.hit.range.end)
                                                    )
                                                    onLinkClick(note, tap.copy(hit = adjusted))
                                                }
                                            )
                                        }
                                    }
                                }
                                if (selecting) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = null,
                                        modifier = Modifier.size(24.dp).clearAndSetSemantics {}
                                    )
                                }
                            }

                            if (note.attachments.isNotEmpty()) {
                                NoteMediaGrid(
                                    attachments = note.attachments,
                                    repository = repository,
                                    server = server,
                                    onImageClick = onImageClick,
                                    onFileClick = onFileClick
                                )
                            }

                            if (note.tags.isNotEmpty()) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Pills stay compact like the previous clickable labels; 48dp minimums would space wrapped rows apart.
                                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                                    for (t in note.tags) {
                                        Surface(
                                            onClick = { onTagClick(t) },
                                            enabled = enabled && !selecting,
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                        ) {
                                            Text(
                                                text = "#$t",
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    }
                                }
                            }

                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        timestamp(note.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    note.location?.let { loc ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                painter = painterResource(R.drawable.ic_location),
                                                contentDescription = "位置",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                loc.placeholder,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (note.error != null) {
                                        Text(
                                            "需要处理",
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

private val TAG_ONLY_LINE = Regex("^(?:\\s*#[\\p{L}\\p{N}_+/-]+)+\\s*$")

private fun previewCardContent(content: String, hasTags: Boolean): String {
    val trimmed = content.trim()
    if (!hasTags || trimmed.isEmpty()) return trimmed
    val lines = trimmed.lines().toMutableList()
    while (lines.isNotEmpty() && (lines.last().isBlank() || TAG_ONLY_LINE.matches(lines.last()))) {
        lines.removeAt(lines.lastIndex)
    }
    val stripped = lines.joinToString("\n").trim()
    return stripped.ifBlank { trimmed }
}

private fun hasSecondaryFilterChips(filter: NoteFilter): Boolean =
    filter.tag != null || filter.view != null || filter.attachments != AttachmentFilter.ANY || filter.state != NoteState.NORMAL

@Composable
private fun SectionHeader(label: String) {
    Text(label, Modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp).semantics { heading() },
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

fun timestamp(time: Long): String = DateTimeFormatter.ofPattern("M月d日 HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(time))

private data class CardLinkTap(val note: NotePreview, val tap: LinkTapInfo)
private data class CardLinkEdit(val note: NotePreview, val hit: LinkHit)

private suspend fun replaceCardLink(
    repository: NoteRepository,
    noteId: String,
    expectedContent: String,
    hit: LinkHit,
    replacement: String,
): Boolean {
    val current = repository.get(noteId) ?: return false
    if (current.content != expectedContent) return false
    if (hit.range.start < 0 || hit.range.end > current.content.length) return false
    val updated = current.content.replaceRange(hit.range.start, hit.range.end, replacement)
    val delta = replacement.length - (hit.range.end - hit.range.start)
    val start = current.selectionStart.let { if (it >= hit.range.end) it + delta else it }.coerceIn(0, updated.length)
    val end = current.selectionEnd.let { if (it >= hit.range.end) it + delta else it }.coerceIn(0, updated.length)
    repository.saveEdit(noteId, EditSnapshot(updated, start, end, current.scroll))
    return true
}

private enum class ScreenKind { NOTES, SETTINGS, EDITOR }

private data class AppScreen(val noteId: String?, val editorKey: String?, val settings: Boolean) {
    val kind get() = when { noteId != null -> ScreenKind.EDITOR; settings -> ScreenKind.SETTINGS; else -> ScreenKind.NOTES }
}
