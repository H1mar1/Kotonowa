package com.example.kotonowa.presentation.calendar.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Step 84：長押しで開く「すばやく編集」の小窓（画面の下からせり上がる）。
 *
 * 頭脳は作成・編集画面と同じ [ScheduleEditViewModel] を使う。住所の欄（itemId / date）も同じ名前なので、
 * 読み込み・保存・入力の確かめ・リマインダー・つながった予定の書き写しは、全部今までの仕組みがそのまま働く。
 * この小窓が持つのは「よく直す欄だけを並べた見た目」だけ。
 *
 * @param onSaved 保存が終わったら鳴らす（NavHost が小窓を閉じる）
 * @param onDismiss 小窓の外が押されたら鳴らす（保存せずに閉じる）
 * @param onOpenFullEditor ［すべて編集］が押されたら鳴らす（NavHost が今までの作成・編集画面へ行き先を決める）
 */
@Composable
fun QuickEditSheet(
    onSaved: () -> Unit,
    onDismiss: () -> Unit,
    onOpenFullEditor: () -> Unit,
    viewModel: ScheduleEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // 作成・編集画面と同じ：保存が終わった旗を見て、呼び鈴を鳴らすだけ（Step 17-E-4）
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    // 小窓の外（上の暗いところ）を押したら閉じる。押した跡（波紋）は出さない
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                // 小窓の中を押しても、外の「閉じる」まで届かないようにする（何もしない押し場所で受け止める）
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()   // キーボードが出たら、その分だけ小窓を持ち上げる
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 上の小さな取っ手（「下から出てきた小窓」の目印）
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(32.dp)
                        .height(4.dp)
                        .background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            RoundedCornerShape(2.dp),
                        ),
                )

                // 見出し・［すべて編集］・［保存］
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = when {
                            uiState.isEditMode && uiState.itemType == ScheduleItemType.TASK -> "タスクを編集"
                            uiState.isEditMode -> "予定を編集"
                            uiState.itemType == ScheduleItemType.TASK -> "新しいタスク"
                            else -> "新しい予定"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onOpenFullEditor, enabled = !uiState.isSaving) {
                        Text("すべて編集")
                    }
                    Button(onClick = viewModel::save, enabled = !uiState.isSaving && !uiState.isLoading) {
                        Text(if (uiState.isSaving) "保存中…" else "保存")
                    }
                }

                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    return@Column
                }

                // 予定 / タスクの切り替えは、新しく作るときだけ（直すときに種類は変えない）
                if (!uiState.isEditMode) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = uiState.itemType == ScheduleItemType.EVENT,
                            onClick = { viewModel.onItemTypeChange(ScheduleItemType.EVENT) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) { Text("予定") }
                        SegmentedButton(
                            selected = uiState.itemType == ScheduleItemType.TASK,
                            onClick = { viewModel.onItemTypeChange(ScheduleItemType.TASK) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) { Text("タスク") }
                    }
                }

                OutlinedTextField(
                    // TODO(84-A-3) 題名の欄に出す今の文字と、打たれたら鳴らす係
                    //   誰の：状態（uiState）の title を出す ／ 打たれたら：頭脳（viewModel）の onTitleChange に渡す
                    //   お手本：作成画面 ScheduleEditScreen の「タイトル」の欄（value = uiState.title, onValueChange = onTitleChange）。
                    //   ここには呼び鈴の箱が無いので、頭脳の係をそのまま渡す（viewModel::〇〇。grammar §1-(78) の ①）
                    value = uiState.title,
                    onValueChange = viewModel::onTitleChange,
                    label = { Text("タイトル") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                // 日時（作成画面の「まとまり 2」と同じ部品を使い回す）
                when (uiState.itemType) {
                    ScheduleItemType.EVENT -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("終日")
                            Switch(checked = uiState.allDay, onCheckedChange = viewModel::onAllDayChange)
                        }
                        DateTimeField(
                            label = "開始",
                            date = uiState.startDate,
                            time = uiState.startTime,
                            showTime = !uiState.allDay,
                            onDateClick = { viewModel.onPickerOpen(PickerTarget.START_DATE) },
                            onTimeClick = { viewModel.onPickerOpen(PickerTarget.START_TIME) },
                        )
                        DateTimeField(
                            label = "終了",
                            date = uiState.endDate,
                            time = uiState.endTime,
                            showTime = !uiState.allDay,
                            onDateClick = { viewModel.onPickerOpen(PickerTarget.END_DATE) },
                            onTimeClick = { viewModel.onPickerOpen(PickerTarget.END_TIME) },
                        )
                    }

                    ScheduleItemType.TASK -> DateTimeField(
                        label = "期限",
                        date = uiState.dueDate,
                        time = uiState.dueTime,
                        showTime = true,
                        onDateClick = { viewModel.onPickerOpen(PickerTarget.DUE_DATE) },
                        onTimeClick = { viewModel.onPickerOpen(PickerTarget.DUE_TIME) },
                    )
                }

                OutlinedTextField(
                    // TODO(84-A-4) メモの欄。84-A-3 と同じ形（title → description、onTitleChange → onDescriptionChange）
                    value = uiState.description,
                    onValueChange = viewModel::onDescriptionChange,
                    label = { Text("メモ") },
                    modifier = Modifier.fillMaxWidth(),
                )

                // 自分のリマインダー（作成画面と同じ行とメニュー）
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = viewModel::onReminderMenuOpen)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text("自分のリマインダー", modifier = Modifier.padding(start = 12.dp).weight(1f))
                        Text(
                            uiState.reminderMinutesBefore?.let { "${it}分前" } ?: "なし",
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    DropdownMenu(
                        expanded = uiState.isReminderMenuOpen,
                        onDismissRequest = viewModel::onReminderMenuDismiss,
                    ) {
                        listOf<Int?>(null, 5, 10, 30).forEach { minutes ->
                            DropdownMenuItem(
                                text = { Text(minutes?.let { "${it}分前" } ?: "なし") },
                                onClick = { viewModel.onReminderChange(minutes) },
                            )
                        }
                    }
                }

                val message = uiState.errorMessage
                if (message != null) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }

                Box(modifier = Modifier.size(8.dp))
            }
        }
    }

    // 日付・時刻のダイアログ（作成画面と同じ部品）
    when (uiState.pickerTarget) {
        PickerTarget.START_DATE -> DateSelectDialog(uiState.startDate, viewModel::onStartDateChange, viewModel::onPickerDismiss)
        PickerTarget.END_DATE -> DateSelectDialog(uiState.endDate, viewModel::onEndDateChange, viewModel::onPickerDismiss)
        PickerTarget.START_TIME -> TimeSelectDialog(uiState.startTime, viewModel::onStartTimeChange, viewModel::onPickerDismiss)
        PickerTarget.END_TIME -> TimeSelectDialog(uiState.endTime, viewModel::onEndTimeChange, viewModel::onPickerDismiss)
        PickerTarget.DUE_DATE -> DateSelectDialog(uiState.dueDate, viewModel::onDueDateChange, viewModel::onPickerDismiss)
        PickerTarget.DUE_TIME -> TimeSelectDialog(uiState.dueTime, viewModel::onDueTimeChange, viewModel::onPickerDismiss)
        null -> {}
    }
}
