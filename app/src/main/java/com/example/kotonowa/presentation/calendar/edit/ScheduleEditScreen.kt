package com.example.kotonowa.presentation.calendar.edit

import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.outlined.Map
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.outlined.Search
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
        onPlaceNameChange = viewModel::onPlaceNameChange,   // Step 81（Claude）
        // TODO(81-D-2-e) 🔍 が押されたら：頭脳の searchPlace を、見た目係にそのまま手渡す（すぐ上の行と同じ形）
        onPlaceSearch = viewModel::searchPlace,
        // Step 81-D-3（Claude。上の行と同じ形）
        onPlacePickerOpen = viewModel::openPlacePicker,
        onPickerPointChange = viewModel::onPickerPointChange,
        onPlacePickerConfirm = viewModel::confirmPickedPlace,
        onPlacePickerDismiss = viewModel::dismissPlacePicker,
        onAllDayChange = viewModel::onAllDayChange,
        onPrivateChange = viewModel::onPrivateChange,   // Step 82（Claude）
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
    onPlaceNameChange: (String) -> Unit,   // Step 81（Claude）
    onPlaceSearch: () -> Unit,             // Step 81-D-2（Claude）
    onPlacePickerOpen: () -> Unit,         // Step 81-D-3（Claude。ここから 4 つ）
    onPickerPointChange: (Double, Double) -> Unit,
    onPlacePickerConfirm: () -> Unit,
    onPlacePickerDismiss: () -> Unit,
    onAllDayChange: (Boolean) -> Unit,
    onPrivateChange: (Boolean) -> Unit,   // Step 82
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
                // Step 81：場所（予定だけ。印と同じ）。入力欄の左に 📍 の絵（Claude）
                if (uiState.itemType == ScheduleItemType.EVENT) {
                    OutlinedTextField(
                        // TODO(81-D-1-e) 欄に出す今の文字と、打たれたときに鳴らす呼び鈴
                        //   お手本：すぐ上のメモの欄の value / onValueChange の 2 行（どちらも「場所」のものに替える）
                        value = uiState.placeName,
                        onValueChange = onPlaceNameChange,
                        label = { Text("場所") },
                        placeholder = { Text("例：渋谷駅、〇〇市△△1-2-3") },
                        leadingIcon = { Icon(Icons.Outlined.Place, contentDescription = null) },
                        // Step 81-D-2：欄の右の 🔍（Claude）。探している間はぐるぐる
                        trailingIcon = {
                            if (uiState.isSearchingPlace) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                IconButton(
                                    // TODO(81-D-2-f) 押されたら鳴らす呼び鈴と、押せるか
                                    //   onClick：上で受け取った〔呼び鈴〕onPlaceSearch（( ) を付けずに渡す。§★）
                                    //   enabled：欄の文字（uiState.placeName）が空でないとき。「空でない」は isNotBlank()（49-D の［送信］と同じ）
                                    onClick = onPlaceSearch,
                                    enabled = uiState.placeName.isNotBlank(),
                                ) {
                                    Icon(Icons.Outlined.Search, contentDescription = "地図で場所を探す")
                                }
                            }
                        },
                        // キーボードの右下を「検索」にして、押したら 🔍 と同じことをする（Claude。grammar §3-(189)）
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onPlaceSearch() }),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    // 欄の下の一言（Claude）。点が決まっていれば「見つかった」、探した結果の一言があればそれ
                    when {
                        uiState.placeLatitude != null && uiState.placeLongitude != null -> Text(
                            text = "📍 地図の場所が見つかりました",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        uiState.placeSearchMessage != null -> Text(
                            text = uiState.placeSearchMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    // Step 81-D-3：［🗺 地図で選ぶ］（Claude）。探している間は押せない
                    OutlinedButton(
                        // TODO(81-D-3-e) 押されたら鳴らす〔呼び鈴〕。上で受け取った onPlacePickerOpen（( ) を付けずに渡す）
                        onClick = onPlacePickerOpen,
                        enabled = !uiState.isSearchingPlace,
                    ) {
                        Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("地図で選ぶ", modifier = Modifier.padding(start = 8.dp))
                    }
                }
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
                // Step 82：非公開のスイッチ（共有カレンダーで、作った本人のときだけ。行の形は Claude）
                if (uiState.canBePrivate) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                            Text("自分だけに表示")
                            Text(
                                "ほかのメンバーには見えません",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            // TODO(82-C-5) 今の値：状態の isPrivate。お手本：上の「終日」の checked = uiState.allDay
                            checked = uiState.isPrivate,
                            onCheckedChange = onPrivateChange,
                        )
                    }
                    HorizontalDivider()
                }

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
                        Text("自分のリマインダー", modifier = Modifier.padding(start = 12.dp).weight(1f))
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
                // TODO(82-C-6) Step 82：非公開のときも出さない。今の条件に「かつ 非公開ではない」を足す
                //   誰の：状態（uiState）の isPrivate が ／ 何か：「いいえ」。「〜ではない」は先頭に !（§4 の !。Step 38-B の if (!uiState.canEdit) と同じ）
                if (uiState.linkTargets.isNotEmpty() && !uiState.isPrivate) {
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

    // Step 81-D-3：「地図で選ぶ」の小窓（Claude）。日付のダイアログと同じく Column の外に置く
    if (uiState.isPlacePickerOpen) {
        PlacePickerDialog(
            latitude = uiState.pickerLatitude,
            longitude = uiState.pickerLongitude,
            onPointChange = onPickerPointChange,
            onConfirm = onPlacePickerConfirm,
            onDismiss = onPlacePickerDismiss,
        )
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
internal fun DateTimeField(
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
internal fun DateSelectDialog(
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
internal fun TimeSelectDialog(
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
            onPlaceNameChange = {},
            onPlaceSearch = {},
            onPlacePickerOpen = {},
            onPickerPointChange = { _, _ -> },
            onPlacePickerConfirm = {},
            onPlacePickerDismiss = {},
            onAllDayChange = {},
            onPrivateChange = {},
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
