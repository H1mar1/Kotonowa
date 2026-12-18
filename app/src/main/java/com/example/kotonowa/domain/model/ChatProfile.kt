package com.example.kotonowa.domain.model

/**
 * トーク画面で、発言の横に出す「その人の今の名前とアイコン」（Step 60）。
 *
 * 発言（ChatMessage）に写した senderName は送ったときの名前なので、名前を変えると古くなる。
 * そこで、グループなら名簿の行、DM なら部屋に関数が書き写した「今の」プロフィールを、uid ごとにこの形で持つ（要件定義書「プロフィールとアイコン」）。
 */
data class ChatProfile(
    val name: String,
    val photoUrl: String?,
    val iconEmoji: String?,
    val iconColor: String?,
)
