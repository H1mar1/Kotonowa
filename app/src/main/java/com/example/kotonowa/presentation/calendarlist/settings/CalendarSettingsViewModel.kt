package com.example.kotonowa.presentation.calendarlist.settings

import androidx.compose.animation.core.updateTransition
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.repository.CalendarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * グループの設定画面の頭脳（Step 59）。形はプロフィール画面の頭脳（ProfileViewModel）とほぼ同じ。
 * 違いは「どのカレンダーか」を住所（calendar_settings/{calendarId}）から受け取ることと、窓口が CalendarRepository なこと。
 */
@HiltViewModel
class CalendarSettingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val calendarRepository: CalendarRepository,
) : ViewModel() {

    // 住所の {calendarId}。この画面は必ず id 付きで開かれるので、無ければ書き間違い（Step 18 の詳細画面と同じ。grammar §4-(87)）
    private val calendarId: String = checkNotNull(savedStateHandle["calendarId"])

    private val _uiState = MutableStateFlow(CalendarSettingsUiState())
    val uiState: StateFlow<CalendarSettingsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            // TODO(59-B-1) 誰の：カレンダーの窓口〔箱〕calendarRepository の ／ 何をする：〔係〕getCalendar で calendarId のカレンダーを 1 回読む
            //   答えは封筒（Result<Calendar?>）。.getOrNull() で中身を取り出す（読めなかった・無かったら null）
            val calendar = calendarRepository.getCalendar(calendarId).getOrNull()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    // TODO(59-B-2) 4 つとも calendar?.〇〇 で入れる。name だけは無ければ ""（58-C-1 と同じ形）
                    name = calendar?.name ?: "",
                    color = calendar?.color,
                    photoUrl = calendar?.photoUrl,
                    iconEmoji = calendar?.iconEmoji,
                )
            }
        }
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    fun onEmojiSelect(emoji: String) {
        _uiState.update { it.copy(iconEmoji = emoji, newPhoto = null, removePhoto = it.photoUrl != null) }
    }

    fun onPhotoPicked(jpeg: ByteArray) {
        _uiState.update { it.copy(newPhoto = jpeg, removePhoto = false, errorMessage = null) }
    }

    fun onPhotoPickFailed() {
        _uiState.update { it.copy(errorMessage = "写真を読めませんでした") }
    }

    /** 保存（ProfileViewModel.save と同じ流れ。写真 → 名前と絵文字） */
    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val name = state.name.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "名前を入力してください") }
            return
        }
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        viewModelScope.launch {
            val newPhoto = state.newPhoto
            val photoResult = when {
                // TODO(59-B-3) 誰の：〔箱〕calendarRepository の ／ 何をする：〔係〕uploadCalendarIcon に calendarId と newPhoto を渡す
                newPhoto != null -> calendarRepository.uploadCalendarIcon(calendarId,newPhoto)
                // TODO(59-B-4) 誰の：同じ窓口の ／ 何をする：〔係〕removeCalendarIcon に calendarId を渡す
                state.removePhoto -> calendarRepository.removeCalendarIcon(calendarId)
                else -> Result.success(Unit)
            }
            // TODO(59-B-5) 写真で失敗していなければ：〔係〕updateCalendarProfile に calendarId・name・state.iconEmoji を渡す（58-C-8 と同じ形）
            val result = if (photoResult.isFailure) photoResult else calendarRepository.updateCalendarProfile(calendarId,name,state.iconEmoji)

            result
                .onSuccess { _uiState.update { it.copy(isSaving = false, isSaved = true) } }
                .onFailure { _uiState.update { it.copy(isSaving = false, errorMessage = "保存できませんでした") } }
        }
    }
}
