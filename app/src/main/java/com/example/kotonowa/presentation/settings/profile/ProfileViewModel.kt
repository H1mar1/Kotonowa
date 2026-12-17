package com.example.kotonowa.presentation.settings.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.ProfileRepository
import com.example.kotonowa.presentation.calendarlist.create.CALENDAR_COLORS
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * プロフィール画面の頭脳（Step 58）。
 *
 * 開いたときに名刺を 1 回だけ読んで入力欄を埋める（見張らない。入力中に外から流れてくると打った内容が消えるため。Step 20 の ⚠️）。
 * 保存では、写真 → 名前と絵文字 の順に窓口を呼ぶ。
 */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val uid = authRepository.currentUser?.uid

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        val myUid = uid ?: return
        viewModelScope.launch {
            // 名刺を 1 回だけもらう（grammar §2-(158)）。読めなければ null（空の入力欄で開く）
            val user = runCatching { profileRepository.observeMyProfile(myUid).first() }.getOrNull()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    // TODO(58-C-1) 名刺の名前〔箱〕user?.displayName を入れる。無ければ ""（入力欄は String なので null にできない）
                    //   お手本：Step 19-C の description = item.description ?: ""
                    name = user?.displayName ?: "",
                    email = user?.email,
                    photoUrl = user?.photoUrl,
                    iconEmoji = user?.iconEmoji,
                    // TODO(58-C-2) 名刺の背景色〔箱〕user?.iconColor を入れる。無ければ CALENDAR_COLORS.first()（5 色の 1 つ目）
                    iconColor = user?.iconColor ?: CALENDAR_COLORS.first(),
                )
            }
        }
    }

    // TODO(58-C-3) 入力された名前〔箱〕name を状態に入れる。お手本：ScheduleEditViewModel の onTitleChange
    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    /** 絵文字を選んだら、写真をやめて絵文字にする（選んだばかりの写真は捨て、今の写真があれば保存時に外す） */
    fun onEmojiSelect(emoji: String) {
        _uiState.update {
            // TODO(58-C-4) copy の中を 3 つ：iconEmoji は emoji、newPhoto は null、removePhoto は「今の写真〔箱〕it.photoUrl が null ではない」
            it.copy(iconEmoji = emoji, newPhoto = null, removePhoto = it.photoUrl != null)
        }
    }

    // TODO(58-C-5) 選んだ背景色〔箱〕color を状態の iconColor に入れる（58-C-3 と同じ形）
    fun onColorSelect(color: String) {
        _uiState.update { it.copy(iconColor = color) }
    }

    /** 写真を選んだら（256px の JPEG に縮めたあと）、それを出す。今の写真を外す予定は取り消す */
    fun onPhotoPicked(jpeg: ByteArray) {
        _uiState.update { it.copy(newPhoto = jpeg, removePhoto = false, errorMessage = null) }
    }

    fun onPhotoPickFailed() {
        _uiState.update { it.copy(errorMessage = "写真を読めませんでした") }
    }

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
            // ① 写真。選んだ写真があれば置く／外すことにしていれば外す／どちらでもなければ何もしない（成功扱い）
            val photoResult = when {
                // TODO(58-C-6) 誰の：プロフィールの窓口〔箱〕profileRepository の ／ 何をする：〔係〕uploadPhoto で newPhoto を置く
                newPhoto != null -> profileRepository.uploadPhoto(newPhoto)
                // TODO(58-C-7) 誰の：同じ窓口の ／ 何をする：〔係〕removePhoto で今の写真を外す
                state.removePhoto -> profileRepository.removePhoto()
                else -> Result.success(Unit)
            }
            // ② 名前と絵文字。写真で失敗していたら、そこで止める（その失敗をそのまま答えにする）
            // TODO(58-C-8) 誰の：同じ窓口の ／ 何をする：〔係〕updateProfile に name・state.iconEmoji・state.iconColor を渡す
            val result = if (photoResult.isFailure) photoResult else profileRepository.updateProfile(name, state.iconEmoji, state.iconColor)

            result
                .onSuccess { _uiState.update { it.copy(isSaving = false, isSaved = true) } }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = "保存できませんでした"
                        )
                    }
                }
        }
    }
}
