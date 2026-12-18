package com.example.kotonowa.domain.model

import java.time.Instant

/**
 * グループのトーク 1 つ（Phase 5 / Step 51-H）。トーク一覧の 1 行になる。
 *
 * 中身は共有カレンダーの書類 `calendars/{id}` から、トーク一覧に要る分だけを取り出したもの。
 * カレンダーの型（[Calendar]）に最後の発言を足さず、別の型にしたのは、
 * 「部屋（カレンダー）」の型にチャットの話を混ぜないため（2026-11-27 にユーザーが選択）。
 * DM の [DirectChat] と同じ形にそろえてあるので、頭脳で 2 つを 1 つの並びに混ぜやすい。
 *
 * @property id 共有カレンダーの id（グループのトークの id でもある）
 * @property name カレンダーの名前（一覧の行の名前になる）
 * @property color カレンダーの色（一覧の行の丸。"#4CAF50" のような文字）
 * @property lastMessageText 最後の発言の本文
 * @property lastMessageAt 最後の発言の時刻
 */
data class GroupChat(
    val id: String,
    val name: String,
    val color: String,
    // TODO(51-H-1) 最後の発言の本文と時刻。まだ誰も話していないと、どちらも無い
    //   2 行とも、DirectChat の最後の 2 行（51-A-3）をそのまま写せばよい
    //   〔型〕の欄：本文は String に「無し」の印 ?、時刻は Instant に ?
    val lastMessageText: String?,
    val lastMessageAt: Instant?,
    // Step 60：グループのアイコン（Step 59 でカレンダーに足した写真と絵文字）。トーク一覧の行に出す（Claude が書いた）
    val photoUrl: String? = null,
    val iconEmoji: String? = null,
)
