package com.example.kotonowa.presentation.settings.profile

import com.example.kotonowa.presentation.calendarlist.create.CALENDAR_COLORS

/** 絵文字アイコンの候補（Step 58） */
val ICON_EMOJIS = listOf("😀", "🐱", "🐶", "🐻", "🐼", "🦊", "🐸", "🌸", "⭐", "🎵")

/**
 * プロフィール画面の状態（Step 58）。
 *
 * 写真は 3 つの箱で持つ。
 * - photoUrl … 今、名刺に入っている写真の場所（開いたときに読む）
 * - newPhoto … 今選んだばかりの写真の中身（まだ倉庫に置いていない）
 * - removePhoto … 保存したら今の写真を外すか（絵文字に切り替えたとき true）
 * 保存を押すまで倉庫には触らないので、［戻る］で抜ければ何も変わらない。
 */
@Suppress("ArrayInDataClass") // ByteArray は中身で比べない（画面の書き直しの判定には影響しない）
data class ProfileUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val newPhoto: ByteArray? = null,
    val removePhoto: Boolean = false,
    val iconEmoji: String? = null,
    val iconColor: String = CALENDAR_COLORS.first(),
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
)

/** 画面に出す写真：選んだばかりの写真 → 今の写真（外すことにしていなければ）→ なし。AvatarIcon の photo に渡す */
val ProfileUiState.shownPhoto: Any?
    get() = newPhoto ?: photoUrl.takeIf { !removePhoto }
