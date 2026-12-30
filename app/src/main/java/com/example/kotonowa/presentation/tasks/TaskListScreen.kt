package com.example.kotonowa.presentation.tasks

import androidx.compose.material.icons.outlined.Lock
import java.util.Locale
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.time.LocalDate
import androidx.core.graphics.toColorInt
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Checkbox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.ui.theme.KotonowaTheme
import java.time.Instant

/**
 * タスク一覧画面（Step 47）。ViewModel 係。見た目は [TaskListContent]。
 *
 * @param onItemClick 行が押されたら、そのタスクの id で鳴らす呼び鈴（詳細画面へ。ホームの onItemClick と同じ）
 * @param bottomBar 画面の下に置く部品（47-E で「カレンダー／タスク」のタブを渡す）
 */
@Composable
fun TaskListScreen(
    onItemClick: (String) -> Unit,
    onQuickEdit: (String) -> Unit,   // Step 84：行の長押しで、すばやく編集の小窓
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
    viewModel: TaskListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    TaskListContent(
        uiState = uiState,
        onFilterChange = viewModel::onFilterChange,
        onToggleCompleted = viewModel::toggleCompleted,
        onItemClick = onItemClick,
        onQuickEdit = onQuickEdit,
        bottomBar = bottomBar,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskListContent(
    uiState: TaskListUiState,
    onFilterChange: (TaskFilter) -> Unit,
    onToggleCompleted: (ScheduleItem.Task) -> Unit,
    onItemClick: (String) -> Unit,
    onQuickEdit: (String) -> Unit,   // Step 84
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
) {
    // ---- 行を絞って並べる（画面の仕事。Step 23 の dayItems と同じ考え方） ----
    // 今の時刻。これより前の期限の未完了タスクが「期限切れ」
    val now = Instant.now()

    // 未完了を期限の近い順に（§4-(125) sortedBy）
    val incompleteRows = uiState.rows
        .filter { row -> !row.task.isCompleted }
        .sortedBy { row -> row.task.dueAt }

    // Step 73：未完了を「期限切れ・今日・明日・今週・それ以降」に分ける（Claude）
    val sections = incompleteRows.toSections(now)

    // TODO(47-D-2) 完了したものを、期限の新しい順に（新しい＝大きい順。sortedBy の逆向きの sortedByDescending。grammar §4-(144)）
    //   すぐ上の incompleteRows と同じ形。filter の条件から ! を取り、並べ替えの道具を替える
    val completedRows = uiState.rows
        .filter { row -> row.task.isCompleted }
        .sortedByDescending { row -> row.task.dueAt }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("タスク") }) },
        bottomBar = bottomBar,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // ---- 未完了／完了の切り替え（Step 17 の予定／タスクの切り替えと同じ部品） ----
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                SegmentedButton(
                    // TODO(47-D-3) 選ばれているか：状態の filter が「未完了」と同じか（ScheduleEditScreen の itemType の行と同じ形）
                    selected = uiState.filter== TaskFilter.INCOMPLETE,
                    // TODO(47-D-4) 押されたら：呼び鈴 onFilterChange を「未完了」で鳴らす
                    onClick = { onFilterChange(TaskFilter.INCOMPLETE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) { Text("未完了") }
                SegmentedButton(
                    // TODO(47-D-5) 47-D-3 / 47-D-4 の「完了」版
                    selected = uiState.filter== TaskFilter.COMPLETED,
                    onClick = { onFilterChange(TaskFilter.COMPLETED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) { Text("完了") }
            }

            // ---- 一覧（読み込み中・エラーのときは出し分け。カレンダー画面の下半分と同じ形） ----
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                val errorMessage = uiState.errorMessage
                val isIncomplete = uiState.filter == TaskFilter.INCOMPLETE
                when {
                    uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                    errorMessage != null -> Text(
                        errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center),
                    )

                    // Step 73：0 件なら、真ん中に絵と一言（Claude）
                    isIncomplete && incompleteRows.isEmpty() ->
                        EmptyState("やることは全部終わりました", modifier = Modifier.align(Alignment.Center))

                    !isIncomplete && completedRows.isEmpty() ->
                        EmptyState("完了したタスクはまだありません", modifier = Modifier.align(Alignment.Center))

                    else -> LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (isIncomplete) {
                            sections.forEach { section ->
                                item(key = "header_${section.kind}") {
                                    SectionHeader(
                                        text = section.kind.label,
                                        count = section.rows.size,
                                        // 期限切れは見出しを赤に（error 色）
                                        color = if (section.kind == TaskSection.OVERDUE) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.primary,
                                    )
                                }
                                items(section.rows, key = { row -> row.task.id }) { row ->
                                    TaskRow(row, isOverdue = section.kind == TaskSection.OVERDUE, onToggleCompleted, onItemClick, onQuickEdit)
                                }
                            }
                        } else {
                            items(completedRows, key = { row -> row.task.id }) { row ->
                                TaskRow(row, isOverdue = false, onToggleCompleted, onItemClick, onQuickEdit)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Step 73：未完了のタスクを分ける見出し（Claude）。上から順に並ぶ */
private enum class TaskSection(val label: String) {
    OVERDUE("期限切れ"),
    TODAY("今日"),
    TOMORROW("明日"),
    THIS_WEEK("今週"),
    LATER("それ以降"),
}

private data class TaskSectionRows(val kind: TaskSection, val rows: List<TaskRowItem>)

/**
 * Step 73：期限の近い順に並んだ未完了の行を、見出しごとに分ける（Claude）。中身の無い見出しは返さない。
 *  期限切れ … 期限が今より前（今日の 9:00 が過ぎていれば、今日の分でも期限切れ）
 *  今日・明日 … 期限の日付が今日・明日
 *  今週 … あさって〜今週の土曜（カレンダーと同じく日曜始まり）
 *  それ以降 … その先
 */
private fun List<TaskRowItem>.toSections(now: Instant): List<TaskSectionRows> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val tomorrow = today.plusDays(1)
    // 日曜始まりの週の最後（土曜）。DayOfWeek.value は月曜 1〜日曜 7 なので % 7 で日曜を 0 にする（Step 23 と同じ）
    val endOfWeek = today.plusDays((6 - today.dayOfWeek.value % 7).toLong())

    val grouped = groupBy { row ->
        val date = row.task.dueAt.atZone(zone).toLocalDate()
        when {
            row.task.dueAt < now -> TaskSection.OVERDUE
            date == today -> TaskSection.TODAY
            date == tomorrow -> TaskSection.TOMORROW
            date <= endOfWeek -> TaskSection.THIS_WEEK
            else -> TaskSection.LATER
        }
    }
    // 見出しの順（enum に書いた順）に並べ、中身のある見出しだけ残す
    return TaskSection.entries.mapNotNull { kind ->
        grouped[kind]?.let { rows -> TaskSectionRows(kind, rows) }
    }
}

/**
 * Step 73：1 行（Claude）。左に完了のチェック、右に題名、その下に「期限・カレンダーの色の丸と名前」。
 * 行どうしは細い線で区切る（カードにしないので、1 画面にたくさん入る）。
 */
@Composable
private fun TaskRow(
    row: TaskRowItem,
    isOverdue: Boolean,
    onToggleCompleted: (ScheduleItem.Task) -> Unit,
    onItemClick: (String) -> Unit,
    onQuickEdit: (String) -> Unit,   // Step 84
) {
    val task = row.task
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Step 84：押す＝詳細、長押し＝すばやく編集（ホームの行と同じ。grammar §3-(149)）
                .combinedClickable(
                    onClick = { onItemClick(task.id) },
                    // TODO(84-B-1) 書き換えてよい（row.canEdit）かつ 写しではない（task.linkedFrom が無し）なら onQuickEdit、
                    //   そうでなければ onItemClick（どちらも task.id を添える）。お手本：ホームの openQuickEdit の中の 1 行
                    onLongClick = { if (row.canEdit && task.linkedFrom == null) onQuickEdit(task.id) else onItemClick(task.id) },
                )
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggleCompleted(task) },
                enabled = row.canEdit,
            )
            Column(modifier = Modifier.weight(1f)) {
                // Step 82：題名の右に、非公開なら小さな 🔒（Claude が Row に組み替えた）
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // TODO(82-D-4) 出す条件：このタスク（task）が非公開か（82-D-3 と同じ形。〔箱〕の名前が item ではなく task）
                    if (task.isPrivate) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = "非公開",
                            modifier = Modifier.padding(start = 4.dp).size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        task.dueAt.atZone(ZoneId.systemDefault()).format(DUE_FORMATTER),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, end = 12.dp),
                    )
                    val dotColor = row.calendarColor?.let { hex -> Color(hex.toColorInt()) } ?: MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(dotColor, CircleShape),
                    )
                    Text(
                        row.calendarName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 52.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

/** 見出し（Step 73 で件数を添えた） */
@Composable
private fun SectionHeader(text: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = color)
        Text(
            "$count",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** Step 73：0 件のときの案内（Claude）。大きなチェックの絵と一言 */
@Composable
private fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            Icons.Outlined.CheckCircle,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
        )
        Text(
            text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

/** 期限の書き方（曜日は日本語。Step 64） */
private val DUE_FORMATTER = DateTimeFormatter.ofPattern("M/d(E) HH:mm", Locale.JAPAN)

// ---- Preview：期限切れ 1 件・これから 1 件（閲覧者のカレンダー）・完了 1 件 ----

private fun previewTask(id: String, title: String, due: String, completed: Boolean) = ScheduleItem.Task(
    id = id,
    calendarId = "c",
    title = title,
    description = null,
    createdBy = "u",
    updatedAt = Instant.parse("2026-11-20T00:00:00Z"),
    dueAt = Instant.parse(due),
    isCompleted = completed,
)

private val PREVIEW_ROWS = listOf(
    TaskRowItem(previewTask("1", "レポート提出", "2020-11-20T14:59:00Z", false), "school", canEdit = true, calendarColor = "#3F6FB5"),
    TaskRowItem(previewTask("2", "買い物", "2099-11-23T09:00:00Z", false), "マイカレンダー", canEdit = true),
    TaskRowItem(previewTask("3", "掃除当番", "2099-11-30T09:00:00Z", false), "家族", canEdit = false),
    TaskRowItem(previewTask("4", "申込書", "2026-11-18T09:00:00Z", true), "school", canEdit = true),
)

@Preview(showBackground = true)
@Composable
private fun TaskListIncompletePreview() {
    KotonowaTheme {
        TaskListContent(
            uiState = TaskListUiState(rows = PREVIEW_ROWS, isLoading = false),
            onFilterChange = {},
            onToggleCompleted = {},
            onItemClick = {},
            onQuickEdit = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun TaskListCompletedPreview() {
    KotonowaTheme {
        TaskListContent(
            uiState = TaskListUiState(rows = PREVIEW_ROWS, filter = TaskFilter.COMPLETED, isLoading = false),
            onFilterChange = {},
            onToggleCompleted = {},
            onItemClick = {},
            onQuickEdit = {},
        )
    }
}
