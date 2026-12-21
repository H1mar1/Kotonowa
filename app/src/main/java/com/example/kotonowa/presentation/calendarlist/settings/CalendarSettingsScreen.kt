package com.example.kotonowa.presentation.calendarlist.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.presentation.common.BackIconButton
import com.example.kotonowa.presentation.common.AvatarIcon
import com.example.kotonowa.presentation.common.IconPicker
import com.example.kotonowa.presentation.common.loadSquareJpeg
import kotlinx.coroutines.launch

/**
 * グループの設定画面（Step 59。Claude が書いた）。グループ（共有カレンダー）の名前とアイコンを変える。
 * 見た目はプロフィール画面から「背景の色」を除いたもの（背景はカレンダーの色）。
 */
@Composable
fun CalendarSettingsScreen(
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: CalendarSettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { loadSquareJpeg(context, uri) }
                    .onSuccess { jpeg -> viewModel.onPhotoPicked(jpeg) }
                    .onFailure { viewModel.onPhotoPickFailed() }
            }
        }
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    CalendarSettingsContent(
        uiState = uiState,
        onNameChange = viewModel::onNameChange,
        onPickPhoto = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onEmojiSelect = viewModel::onEmojiSelect,
        onSave = viewModel::save,
        onNavigateBack = onNavigateBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarSettingsContent(
    uiState: CalendarSettingsUiState,
    onNameChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onEmojiSelect: (String) -> Unit,
    onSave: () -> Unit,
    onNavigateBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("グループの設定") },
                navigationIcon = { BackIconButton(onClick = onNavigateBack) },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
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
            AvatarIcon(
                photo = uiState.shownPhoto,
                emoji = uiState.iconEmoji,
                color = uiState.color,
                name = uiState.name,
                size = 96.dp,
            )
            Spacer(Modifier.height(12.dp))
            IconPicker(
                selectedEmoji = uiState.iconEmoji,
                showingPhoto = uiState.shownPhoto != null,
                onPickPhoto = onPickPhoto,
                onEmojiSelect = onEmojiSelect,
            )

            Spacer(Modifier.height(20.dp))
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text("グループ名（カレンダー名）") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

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
private fun CalendarSettingsContentPreview() {
    CalendarSettingsContent(
        uiState = CalendarSettingsUiState(isLoading = false, name = "school", color = "#2196F3", iconEmoji = "🌸"),
        onNameChange = {},
        onPickPhoto = {},
        onEmojiSelect = {},
        onSave = {},
        onNavigateBack = {},
    )
}
