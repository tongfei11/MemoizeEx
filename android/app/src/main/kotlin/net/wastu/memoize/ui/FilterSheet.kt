package net.wastu.memoize.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import net.wastu.memoize.data.AttachmentFilter
import net.wastu.memoize.data.NoteFilter
import net.wastu.memoize.data.NoteRepository
import net.wastu.memoize.data.NoteSort
import net.wastu.memoize.data.NoteState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(
    notes: NoteRepository,
    filter: NoteFilter,
    onDismiss: () -> Unit,
    onChange: (NoteFilter) -> Unit,
) {
    var tags by remember(notes) { mutableStateOf(emptyList<String>()) }
    val views by remember(notes) { notes.observeViews() }.collectAsStateWithLifecycle(emptyList())
    LaunchedEffect(notes) { tags = notes.tags() }
    val sheet = rememberBottomSheetState(initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "排序与筛选",
                    Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge
                )
                TextButton(
                    onClick = { onChange(NoteFilter(query = filter.query, space = filter.space)) },
                    enabled = filter.tag != null || filter.view != null ||
                        filter.attachments != AttachmentFilter.ANY ||
                        filter.state != NoteState.NORMAL || filter.sort != NoteSort.NEWEST
                ) {
                    Text("重置")
                }
            }
            Spacer(Modifier.height(16.dp))
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "排序方式",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ConnectedChoices(NoteSort.entries, filter.sort, { sort ->
                            when (sort) {
                                NoteSort.NEWEST -> "最新创建"
                                NoteSort.OLDEST -> "最早创建"
                                NoteSort.UPDATED -> "最近更新"
                            }
                        }) { onChange(filter.copy(sort = it)) }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "笔记状态",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ConnectedChoices(NoteState.entries, filter.state, { if (it == NoteState.NORMAL) "正常" else "已归档" }) {
                            onChange(filter.copy(state = it))
                        }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "附件类型",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ConnectedChoices(AttachmentFilter.entries, filter.attachments, { attachment ->
                            when (attachment) {
                                AttachmentFilter.ANY -> "全部"
                                AttachmentFilter.IMAGES -> "图片"
                                AttachmentFilter.FILES -> "文件"
                            }
                        }) { onChange(filter.copy(attachments = it)) }
                    }
                }
                if (tags.isNotEmpty() || filter.tag != null) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "标签",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = filter.tag == null,
                                    onClick = { onChange(filter.copy(tag = null)) },
                                    shape = CircleShape,
                                    border = null,
                                    colors = chipColors,
                                    label = { Text("全部标签") }
                                )
                                val allTags = if (filter.tag != null && filter.tag !in tags) (tags + filter.tag).sorted() else tags
                                for (tag in allTags) {
                                    FilterChip(
                                        selected = filter.tag == tag,
                                        onClick = { onChange(filter.copy(tag = if (filter.tag == tag) null else tag)) },
                                        shape = CircleShape,
                                        border = null,
                                        colors = chipColors,
                                        label = { Text("#$tag") }
                                    )
                                }
                            }
                        }
                    }
                }
                if (views.isNotEmpty() || filter.view != null) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "视图",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = filter.view == null,
                                    onClick = { onChange(filter.copy(view = null)) },
                                    shape = CircleShape,
                                    border = null,
                                    colors = chipColors,
                                    label = { Text("全部视图") }
                                )
                                for (view in views) {
                                    FilterChip(
                                        selected = filter.view == view.name,
                                        onClick = {
                                            onChange(filter.copy(view = if (filter.view == view.name) null else view.name))
                                        },
                                        shape = CircleShape,
                                        border = null,
                                        colors = chipColors,
                                        leadingIcon = view.icon.takeIf { it.isNotBlank() }?.let { icon ->
                                            { SpaceGlyph(icon, size = 16.dp) }
                                        },
                                        label = {
                                            Text(
                                                view.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shapes = ButtonDefaults.shapes()) {
                    Text("应用")
                }
            }
        }
    }
}
