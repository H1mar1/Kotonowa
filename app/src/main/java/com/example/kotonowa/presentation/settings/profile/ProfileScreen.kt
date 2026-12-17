package com.example.kotonowa.presentation.settings.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.presentation.calendarlist.create.CALENDAR_COLORS
import com.example.kotonowa.presentation.common.AvatarIcon
import com.example.kotonowa.presentation.common.loadSquareJpeg
import kotlinx.coroutines.launch

/**
 * プロフィール画面（Step 58）。名前と、アイコン（写真か絵文字＋背景色）を変える。
 * 形は Step 17 の作成画面と同じ 2 段（Screen ＝ 頭脳係、Content ＝ 見た目係）。
 */
@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 写真を選ぶ画面（Android の写真ピッカー）を開く係（grammar §8-(101) の呼び出し口と同じ形。§8-(171)）。選ばれたら uri が届く（やめたら null）。
    // 届いた写真を 256px の JPEG に縮めてから頭脳に渡す（重いので裏で。Claude が書いた）
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { loadSquareJpeg(context, uri) }
                    .onSuccess { jpeg -> viewModel.onPhotoPicked(jpeg) }
                    .onFailure { viewModel.onPhotoPickFailed() }
            }
        }
    }

    // 保存できたら戻る（Step 17 の isSaved と同じ分担）
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    ProfileContent(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onPickPhoto = {
            pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onEmojiSelect = viewModel::onEmojiSelect,
        onColorSelect = viewModel::onColorSelect,
        onSave = viewModel::save,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileContent(
    uiState: ProfileUiState,
    onNameChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onEmojiSelect: (String) -> Unit,
    onColorSelect: (String) -> Unit,
    onSave: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("プロフィール") },
                navigationIcon = { TextButton(onClick = onNavigateBack) { Text("戻る") } },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier
                .fillMaxSize()
                .padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 今のアイコン（保存前の選択も反映）
            AvatarIcon(
                photo = uiState.shownPhoto,
                emoji = uiState.iconEmoji,
                color = uiState.iconColor,
                name = uiState.name,
                size = 96.dp,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onPickPhoto) { Text("写真を選ぶ") }

            Spacer(Modifier.height(16.dp))
            Text("または絵文字", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
            // 絵文字の候補を 5 個ずつ 2 段に並べる
            ICON_EMOJIS.chunked(5).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { emoji ->
                        FilterChip(
                            // 写真を出しているときは、どの絵文字も選ばれていない扱い
                            selected = uiState.shownPhoto == null && uiState.iconEmoji == emoji,
                            // TODO(58-C-9) 押されたら：絵文字を選んだ呼び鈴〔呼び鈴〕onEmojiSelect を、この emoji〔箱〕を渡して鳴らす
                            //   { } で包むのを忘れずに（包まないと描いた瞬間に鳴る。35-E の ⚠️）
                            onClick = { onEmojiSelect(emoji) },
                            label = { Text(emoji) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("背景の色（絵文字・頭文字のとき）", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CALENDAR_COLORS.forEach { hex ->
                    Surface(
                        shape = CircleShape,
                        color = Color(hex.toColorInt()),
                        // 選ばれている色に枠（Step 32 の色の丸と同じ）
                        border = if (uiState.iconColor == hex) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
                        modifier = Modifier
                            .size(36.dp)
                            // TODO(58-C-10) 押されたら：色を選んだ呼び鈴〔呼び鈴〕onColorSelect を、この hex〔箱〕を渡して鳴らす（58-C-9 と同じ形）
                            .clickable(onClick = { onColorSelect(hex) }),
                    ) {}
                }
            }

            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text("アカウント名") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            val email = uiState.email
            if (email != null) {
                Text(email, style = MaterialTheme.typography.bodySmall, modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp))
            }

            val error = uiState.errorMessage
            if (error != null) {
                Spacer(Modifier.height(8.dp))
                Text(error, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(20.dp))
            Button(onClick = onSave, enabled = !uiState.isSaving, modifier = Modifier.fillMaxWidth()) {
                Text(if (uiState.isSaving) "保存中…" else "保存")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileContentPreview() {
    ProfileContent(
        uiState = ProfileUiState(isLoading = false, name = "ひまり", email = "test@example.com", iconEmoji = "🐱"),
        onNameChange = {},
        onPickPhoto = {},
        onEmojiSelect = {},
        onColorSelect = {},
        onSave = {},
        onNavigateBack = {},
    )
}
