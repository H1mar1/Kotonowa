package com.example.kotonowa.presentation.calendarlist.settings

/**
 * グループの設定画面の状態（Step 59）。写真の 3 つの箱の考え方はプロフィール画面（ProfileUiState）と同じ。
 * 背景の色はカレンダーの色（color）で、この画面では変えない。
 */
@Suppress("ArrayInDataClass")
data class CalendarSettingsUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val color: String? = null,
    val photoUrl: String? = null,
    val newPhoto: ByteArray? = null,
    val removePhoto: Boolean = false,
    val iconEmoji: String? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
)

/** 画面に出す写真（ProfileUiState.shownPhoto と同じ決め方） */
val CalendarSettingsUiState.shownPhoto: Any?
    get() = newPhoto ?: photoUrl.takeIf { !removePhoto }
