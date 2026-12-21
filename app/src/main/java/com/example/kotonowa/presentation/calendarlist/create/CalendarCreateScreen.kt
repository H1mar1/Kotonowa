package com.example.kotonowa.presentation.calendarlist.create

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.example.kotonowa.presentation.common.AvatarIcon
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.ui.theme.KotonowaTheme

/**
 * カレンダー作成画面。ViewModel 係。
 *
 * お手本は `presentation/calendar/edit/ScheduleEditScreen`（Screen ＋ Content の 2 段構え）。
 * 画面は `navController` を受け取らず、呼び鈴（`() -> Unit`）だけを持つ。
 *
 * @param onSaved 保存が終わったときに鳴らす呼び鈴。NavHost が一覧へ戻す。
 * @param onNavigateBack 「戻る」を押したときに鳴らす呼び鈴。
 */
@Composable
fun CalendarCreateScreen(
    onSaved: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalendarCreateViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // TODO(32-C-1) 保存が終わった旗を見張り、立ったら呼び鈴を鳴らす（§3-⑬）
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    // TODO(32-C-1) ViewModel の関数を、Content の呼び鈴に繋ぐ（§4-⑲）
    CalendarCreateContent(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onColorChange = viewModel::onColorChange,
        onSaveClick = viewModel::save,
        onNavigateBack = onNavigateBack,
        // TODO(63-A-2) LoginScreen の 63-A-2 と同じ 1 語
        modifier = modifier.systemBarsPadding(),
    )
}

/**
 * 作成画面の見た目。ViewModel を受け取らないので `@Preview` で確認できる。
 */
@Composable
private fun CalendarCreateContent(
    uiState: CalendarCreateUiState,
    onNameChange: (String) -> Unit,
    onColorChange: (String) -> Unit,
    onSaveClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Step 77：予定の作成画面（Step 72）と同じ形。上に「×・題名・［作成］」のバー、中身は角の丸い面（Claude）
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
                "カレンダーを作成",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onSaveClick, enabled = !uiState.isSaving) {
                Text(if (uiState.isSaving) "作成中…" else "作成")
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 見本：入力中の名前と選んだ色で、トーク一覧やメンバー画面に出るアイコンを先に見せる
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            ) {
                AvatarIcon(
                    photo = null,
                    emoji = if (uiState.name.isBlank()) "📅" else null,   // 名前が空のうちは「?」ではなくカレンダーの絵
                    color = uiState.color,
                    name = uiState.name.ifBlank { null },
                    size = 72.dp,
                )
                Text(
                    uiState.name.ifBlank { "新しいカレンダー" },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (uiState.name.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }

            CreateSection(title = "名前") {
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = onNameChange,
                    placeholder = { Text("例：家族、サークル") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            CreateSection(title = "色") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CALENDAR_COLORS.forEach { hex ->
                        val isSelected = hex == uiState.color
                        Surface(
                            onClick = { onColorChange(hex) },
                            shape = CircleShape,
                            color = Color(hex.toColorInt()),
                            modifier = Modifier.size(40.dp),
                        ) {
                            // 選んだ色には白い ✓（枠線より、どれを選んだかがひと目で分かる）
                            if (isSelected) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "選択中",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val message = uiState.errorMessage
            if (message != null) {
                Text(message, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** 見出しつきの角の丸い面（予定の作成画面の EditSection と同じ色・角） */
@Composable
private fun CreateSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Preview(showBackground = true, name = "開いた直後")
@Composable
private fun CalendarCreateContentPreview() {
    KotonowaTheme {
        CalendarCreateContent(
            uiState = CalendarCreateUiState(),
            onNameChange = {},
            onColorChange = {},
            onSaveClick = {},
            onNavigateBack = {},
        )
    }
}

@Preview(showBackground = true, name = "入力済み・青を選択・エラー")
@Composable
private fun CalendarCreateContentFilledPreview() {
    KotonowaTheme {
        CalendarCreateContent(
            uiState = CalendarCreateUiState(
                name = "家族",
                color = CALENDAR_COLORS[1],
                errorMessage = "保存できませんでした",
            ),
            onNameChange = {},
            onColorChange = {},
            onSaveClick = {},
            onNavigateBack = {},
        )
    }
}
