package com.example.kotonowa.presentation.calendar.edit

import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import java.util.Locale
import androidx.compose.foundation.layout.systemBarsPadding
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.ui.theme.KotonowaTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.Instant

/**
 * 予定/タスクの作成画面。
 *
 * ViewModel から状態を受け取り、操作を ViewModel に伝えるだけの役割。
 * 実際の見た目は [ScheduleEditContent] が描く（ViewModel を持たないので Preview で確認できる）。
 *
 * @param onSaved 保存が終わったときに呼ばれる呼び鈴。前の画面に戻るのに使う。
 * @param onNavigateBack 「戻る」を押したときに呼ばれる呼び鈴。
 */

// TODO(64-A) 曜日を日本語で（CalendarScreen の 64-A と同じ）
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("M/d(E)", Locale.JAPAN)
private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun ScheduleEditScreen(
    onSaved: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()


    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    ScheduleEditContent(
        uiState = uiState,
        onItemTypeChange = viewModel::onItemTypeChange,
        onTitleChange = viewModel::onTitleChange,
        onDescriptionChange = viewModel::onDescriptionChange,
        onAllDayChange = viewModel::onAllDayChange,
        // TODO(65-B-5) 印が選ばれたら：頭脳の onMarkChange を、見た目係にそのまま手渡す（すぐ上の行と同じ形）
        onMarkChange = viewModel::onMarkChange,
        onStartDateClick = { viewModel.onPickerOpen(PickerTarget.START_DATE) },
        onStartTimeClick = { viewModel.onPickerOpen(PickerTarget.START_TIME) },
        onEndDateClick = { viewModel.onPickerOpen(PickerTarget.END_DATE) },
        onEndTimeClick = { viewModel.onPickerOpen(PickerTarget.END_TIME) },
        onDueDateClick = { viewModel.onPickerOpen(PickerTarget.DUE_DATE) },
        onDueTimeClick = { viewModel.onPickerOpen(PickerTarget.DUE_TIME) },
        onStartDateChange = viewModel::onStartDateChange,
        onStartTimeChange = viewModel::onStartTimeChange,
        onEndDateChange = viewModel::onEndDateChange,
        onEndTimeChange = viewModel::onEndTimeChange,
        onDueDateChange = viewModel::onDueDateChange,
        onDueTimeChange = viewModel::onDueTimeChange,
        onReminderChange = viewModel::onReminderChange,
        onReminderMenuOpen = viewModel::onReminderMenuOpen,
        onReminderMenuDismiss = viewModel::onReminderMenuDismiss,
        // TODO(55-D-6) チェックが押されたら：頭脳の onLinkTargetToggle を、見た目係にそのまま手渡す（すぐ上の行と同じ形）
        onLinkTargetToggle = viewModel::onLinkTargetToggle,
        // Step 55-E（Claude が書いた）
        onOverwriteAnswer = viewModel::saveCopy,
        onOverwriteDismiss = viewModel::dismissOverwriteDialog,
        onPickerDismiss = viewModel::onPickerDismiss,
        onSaveClick = viewModel::save,
        onNavigateBack = onNavigateBack,
        // TODO(63-A-2) LoginScreen の 63-A-2 と同じ 1 語
        modifier = modifier.systemBarsPadding(),
    )
}

/**
 * 作成画面の見た目。
 *
 * ViewModel を受け取らず、表示に必要なものを引数でもらうだけにしてある。
 * こうしておくと [ScheduleEditContentPreview] で見た目だけ確認できる。
 */
@Composable
private fun ScheduleEditContent(
    uiState: ScheduleEditUiState,
    onItemTypeChange: (ScheduleItemType) -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAllDayChange: (Boolean) -> Unit,
    onMarkChange: (String?) -> Unit,   // Step 65（Claude）
    onStartDateClick: () -> Unit,
    onStartTimeClick: () -> Unit,
    onEndDateClick: () -> Unit,
    onEndTimeClick: () -> Unit,
    onDueDateClick: () -> Unit,
    onDueTimeClick: () -> Unit,
    onStartDateChange: (LocalDate) -> Unit,
    onStartTimeChange: (LocalTime) -> Unit,
    onEndDateChange: (LocalDate) -> Unit,
    onEndTimeChange: (LocalTime) -> Unit,
    onDueDateChange: (LocalDate) -> Unit,
    onDueTimeChange: (LocalTime) -> Unit,
    onReminderChange: (Int?) -> Unit,
    onLinkTargetToggle: (String) -> Unit,
    onOverwriteAnswer: (Boolean) -> Unit,
    onOverwriteDismiss: () -> Unit,
    onReminderMenuOpen: () -> Unit,
    onReminderMenuDismiss: () -> Unit,
    onPickerDismiss: () -> Unit,
    onSaveClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Step 72：上に「×・題名・保存」のバー、その下を「まとまり」ごとの面に分けてスクロール（Claude）
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onNavigateBack, enabled = !uiState.isSaving) {
                Icon(Icons.Filled.Close, contentDescription = "閉じる")
            }
            Text(
                text = when {
                    uiState.isEditMode && uiState.itemType == ScheduleItemType.TASK -> "タスクを編集"
                    uiState.isEditMode -> "予定を編集"
                    uiState.itemType == ScheduleItemType.TASK -> "新しいタスク"
                    else -> "新しい予定"
                },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            // どこまで下へスクロールしても、すぐ押せるよう上に置く
            Button(onClick = onSaveClick, enabled = !uiState.isSaving) {
                Text(if (uiState.isSaving) "保存中…" else "保存")
            }
        }

        Column(
            // Step 65（Claude）：中身が画面より長いので、縦にスクロールできるようにしてある（grammar §3-(179)）
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = uiState.itemType == ScheduleItemType.EVENT,
                    onClick = { onItemTypeChange(ScheduleItemType.EVENT) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                ) {
                    Text("予定")
                }
                SegmentedButton(
                    selected = uiState.itemType == ScheduleItemType.TASK,
                    onClick = { onItemTypeChange(ScheduleItemType.TASK) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                ) {
                    Text("タスク")
                }
            }

            // --- まとまり 1：題名とメモ ---
            EditSection {
                OutlinedTextField(
                    value = uiState.title,
                    onValueChange = onTitleChange,
                    label = { Text("タイトル") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = uiState.description,
                    onValueChange = onDescriptionChange,
                    label = { Text("メモ") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // --- まとまり 2：日時 ---
            EditSection {
                when (uiState.itemType) {
                    ScheduleItemType.EVENT -> {
                        // 終日は「予定」だけの考え方。タスクの期限は一点の時刻なので出さない
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("終日")
                            Switch(
                                checked = uiState.allDay,
                                onCheckedChange = onAllDayChange,
                            )
                        }
                        DateTimeField(
                            label = "開始",
                            date = uiState.startDate,
                            time = uiState.startTime,
                            showTime = !uiState.allDay,
                            onDateClick = onStartDateClick,
                            onTimeClick = onStartTimeClick,
                        )
                        DateTimeField(
                            label = "終了",
                            date = uiState.endDate,
                            time = uiState.endTime,
                            showTime = !uiState.allDay,
                            onDateClick = onEndDateClick,
                            onTimeClick = onEndTimeClick,
                        )
                    }

                    ScheduleItemType.TASK -> {
                        // タスクに「終日」は無いので showTime は常に true
                        DateTimeField(
                            label = "期限",
                            date = uiState.dueDate,
                            time = uiState.dueTime,
                            showTime = true,
                            onDateClick = onDueDateClick,
                            onTimeClick = onDueTimeClick,
                        )
                    }
                }
            }

            // --- まとまり 3：印（予定だけ。Step 65） ---
            if (uiState.itemType == ScheduleItemType.EVENT) {
                MarkPicker(
                    selected = uiState.mark,
                    onSelect = onMarkChange,
                )
            }

            // --- まとまり 4：リマインダーとほかのカレンダー ---
            EditSection {
                // リマインダー（grammar §3-(107)）。メニューは行の上に浮くので、同じ Box に入れる（§3-(96) ①）
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onReminderMenuOpen)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("リマインダー", modifier = Modifier.padding(start = 12.dp).weight(1f))
                        // 選ばれていなければ「なし」、選ばれていればその分数を出す（§4-⑮）
                        Text(
                            uiState.reminderMinutesBefore?.let { "${it}分前" } ?: "なし",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    DropdownMenu(
                        expanded = uiState.isReminderMenuOpen,
                        onDismissRequest = onReminderMenuDismiss,
                    ) {
                        listOf<Int?>(null, 5, 10, 30).forEach { minutes ->
                            DropdownMenuItem(
                                text = { Text(minutes?.let { "${it}分前" } ?: "なし") },
                                onClick = { onReminderChange(minutes) },
                            )
                        }
                    }
                }

                // Step 55-D：ほかのカレンダーにも入れる（候補が無ければ出さない）
                if (uiState.linkTargets.isNotEmpty()) {
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("ほかのカレンダーにも入れる", modifier = Modifier.padding(start = 12.dp))
                    }
                    uiState.linkTargets.forEach { target ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                // TODO(55-D-5) チェックが付いているか：このカレンダーの id（target.calendarId）が、状態の checkedLinkIds の中にあるか（in）
                                checked = target.calendarId in uiState.checkedLinkIds,
                                onCheckedChange = { onLinkTargetToggle(target.calendarId) },
                            )
                            Text(target.name)
                        }
                    }
                    Text(
                        "入れた先にはリマインダーは付きません（付けるときは詳細画面の［追加］から）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Step 55-E：写しの編集なら一言（Claude が書いた）
            if (uiState.isEditingCopy) {
                Text(
                    "🔗 これはほかのカレンダーの予定とつながった写しです。保存するとき、元の予定も書き換えるかを聞きます",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val message = uiState.errorMessage
            if (message != null) {
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    // 「元の予定も書き換えますか？」（Step 55-E。Claude が書いた）
    if (uiState.isOverwriteDialogOpen) {
        AlertDialog(
            onDismissRequest = onOverwriteDismiss,
            title = { Text("元の予定も書き換えますか？") },
            text = {
                Text("はい：元の予定と、ほかのカレンダーに入れた写しも全部変わります\nいいえ：この予定だけ変わり、元とのつながりが切れます")
            },
            confirmButton = {
                Row {
                    // TODO(55-E-8) ［いいえ］が押されたら：誰の：呼び鈴 onOverwriteAnswer を ／ 何をする：「いいえ」（false）を添えて鳴らす
                    //   すぐ右の［はい］（Claude が書いた）と同じ形。添えるものだけ違う
                    TextButton(onClick = { onOverwriteAnswer(false) }) { Text("いいえ") }
                    TextButton(onClick = { onOverwriteAnswer(true) }) { Text("はい") }
                }
            },
            dismissButton = { TextButton(onClick = onOverwriteDismiss) { Text("やめる") } },
        )
    }

    // 開いている旗を見て、対応するダイアログを出す。
    // ダイアログは画面の場所を取らない（別の窓に出る）ので Column の外に置く。
    when (uiState.pickerTarget) {
        PickerTarget.START_DATE -> DateSelectDialog(
            initialDate = uiState.startDate,
            onConfirm = onStartDateChange,
            onDismiss = onPickerDismiss,
        )

        PickerTarget.END_DATE -> DateSelectDialog(
            initialDate = uiState.endDate,
            onConfirm = onEndDateChange,
            onDismiss = onPickerDismiss,
        )

        PickerTarget.START_TIME -> TimeSelectDialog(
            initialTime = uiState.startTime,
            onConfirm = onStartTimeChange,
            onDismiss = onPickerDismiss,
        )

        PickerTarget.END_TIME -> TimeSelectDialog(
            initialTime = uiState.endTime,
            onConfirm = onEndTimeChange,
            onDismiss = onPickerDismiss,
        )

        PickerTarget.DUE_DATE -> DateSelectDialog(
            initialDate = uiState.dueDate,
            onConfirm = onDueDateChange,
            onDismiss = onPickerDismiss,
        )

        PickerTarget.DUE_TIME -> TimeSelectDialog(
            initialTime = uiState.dueTime,
            onConfirm = onDueTimeChange,
            onDismiss = onPickerDismiss,
        )

        null -> {}
    }
}

/** Step 72：まとまり 1 つ分の面（Claude）。角の丸い、背景より少し濃い面の中に縦に並べる */
@Composable
private fun EditSection(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

/**
 * 「ラベル ｜ 日付 ｜ 時刻」の 1 行。
 *
 * 予定の開始/終了とタスクの期限で使い回す。
 * 押されたことを伝えるだけで、ダイアログを出すのは呼ぶ側の仕事。
 */
@Composable
private fun DateTimeField(
    label: String,
    date: LocalDate,
    time: LocalTime,
    showTime: Boolean,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onDateClick) {
                Text(date.format(DATE_FORMATTER))
            }
            if (showTime) {
                TextButton(onClick = onTimeClick) {
                    Text(time.format(TIME_FORMATTER))
                }
            }

        }
    }
}

/**
 * 日付を選ぶダイアログ。
 *
 * ぐるぐる選んでいる途中の値はこのダイアログ自身が持ち（§3-(82)）、
 * OK が押されたときだけ [onConfirm] で外に渡す。キャンセルなら途中の値は捨てる。
 *
 * @param initialDate ダイアログを開いたときに最初に選ばれている日
 * @param onConfirm OK が押されたときに、選ばれた日を渡して呼ぶ呼び鈴
 * @param onDismiss ダイアログを閉じたいときに鳴らす呼び鈴
 */
@Composable
private fun DateSelectDialog(
    initialDate: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        onConfirm(date)
                    }
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },

        ) {
        DatePicker(state = pickerState)

    }
}

/**
 * 時刻を選ぶダイアログ。
 *
 * [DateSelectDialog] と役割は同じで、扱うものが日付ではなく時刻というだけ。
 * 選んでいる途中の値はこのダイアログ自身が持ち（§3-(82)）、
 * OK が押されたときだけ [onConfirm] で外に渡す。
 *
 * 日付のときのようなエポックミリ秒の変換は要らない。
 * [TimePickerState] は「何時」「何分」をそのままの数で持っているため。
 *
 * @param initialTime ダイアログを開いたときに最初に選ばれている時刻
 * @param onConfirm OK が押されたときに、選ばれた時刻を渡して呼ぶ呼び鈴
 * @param onDismiss ダイアログを閉じたいときに鳴らす呼び鈴
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeSelectDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )


    TimePickerDialog(
        onDismissRequest = onDismiss,
        title = { Text("時刻を選択") },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(LocalTime.of(pickerState.hour, pickerState.minute))
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        },
    ) {
        TimePicker(state = pickerState)
    }
}

@Preview(showBackground = true)
@Composable
private fun ScheduleEditContentPreview() {
    KotonowaTheme {
        ScheduleEditContent(
            uiState = ScheduleEditUiState(title = "打ち合わせ"),
            onItemTypeChange = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onAllDayChange = {},
            onMarkChange = {},
            onStartDateClick = {},
            onStartTimeClick = {},
            onEndDateClick = {},
            onEndTimeClick = {},
            onDueDateClick = {},
            onDueTimeClick = {},
            onStartDateChange = {},
            onStartTimeChange = {},
            onEndDateChange = {},
            onEndTimeChange = {},
            onDueDateChange = {},
            onDueTimeChange = {},
            onReminderChange = {},
            onLinkTargetToggle = {},
            onOverwriteAnswer = {},
            onOverwriteDismiss = {},
            onReminderMenuOpen = {},
            onReminderMenuDismiss = {},
            onPickerDismiss = {},
            onSaveClick = {},
            onNavigateBack = {},
        )
    }
}

/** Step 65：予定の印の候補（升目に出す絵文字）。Claude が選んだ 16 個 */
private val EVENT_MARKS = listOf(
    "🎂", "🎉", "❤️", "⭐", "🏥", "💇", "🍽️", "☕",
    "🛒", "✈️", "🚃", "💼", "🏫", "📚", "⚽", "🎵",
)

/**
 * Step 65：印を選ぶ部品（Claude が書いた）。先頭が「●」（印なし ＝ null）、続けて候補 16 個を横 1 列に並べる。
 * プロフィールの絵文字選び（IconPicker）と同じく FilterChip。選ばれているものに ✓ が付く。
 */
@Composable
private fun MarkPicker(
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("カレンダーの印", style = MaterialTheme.typography.titleSmall)
        // Step 72（Claude）：3 段に折り返していたのを、横にスクロールする 1 列にした（縦に短くなる）
        // 「印なし」も選べるよう、先頭に null を 1 つ足した並びにする（List<String?>。§4-⑯）
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            (listOf<String?>(null) + EVENT_MARKS).forEach { mark ->
                FilterChip(
                    selected = selected == mark,
                    onClick = { onSelect(mark) },
                    label = { Text(mark ?: "●") },
                )
            }
        }
    }
}
