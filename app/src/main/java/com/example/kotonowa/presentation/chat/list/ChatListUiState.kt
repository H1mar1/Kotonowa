package com.example.kotonowa.presentation.chat.list

import com.example.kotonowa.domain.model.ChatRoomId
import java.time.Instant

/**
 * トーク一覧の 1 行（Step 51-H）。グループのトークも DM も、この同じ形にそろえて 1 つの並びに混ぜる。
 *
 * 頭脳（[ChatListViewModel]）が GroupChat / DirectChat から作る。画面は「グループか DM か」を気にせず、
 * この形を描くだけ（行き先だけは roomId の種類で分かれる。51-H-C）。
 *
 * @property roomId 押したときに開くトーク（グループ＝Group(カレンダーの id)、DM＝Direct(部屋の id)）
 * @property title 行の名前（グループ＝カレンダー名、DM＝相手の名前）
 * @property color 左の丸の色（グループ＝カレンダーの色）。DM は色を持たないので null（画面は人の絵文字を出す）
 * @property lastMessageText 最後の発言の本文。まだ誰も話していなければ null
 * @property lastMessageAt 最後の発言の時刻。並べる順番にも使う
 * @property hasUnread 読んでいない発言があるか（Step 52-C）。最後の発言が「最後に読んだ時刻」より新しければ true。画面はこれを見て赤い点を出す
 */
data class ChatListRow(
    val roomId: ChatRoomId,
    val title: String,
    val color: String?,
    val lastMessageText: String?,
    val lastMessageAt: Instant?,
    // TODO(52-C-1) 読んでいない発言があるか。〔型〕は「はい／いいえ」（Step 38-B の canEdit と同じ〔型〕）
    //   既定値（= …）は付けない。作る場所（頭脳の 2 か所・Preview）で渡し忘れたら、ビルドが止めてくれる（Step 38-B と同じ考え方）
    val hasUnread: Boolean,
    // Step 60：左の丸いアイコン（グループ＝グループの写真・絵文字／DM＝相手の写真・絵文字）。color はその背景
    val photoUrl: String? = null,
    val iconEmoji: String? = null,
)

/**
 * トーク一覧の状態（Step 49-E → 51-H）。画面はこれを見て描くだけ。
 *
 * @property rows トークの行（グループと DM を混ぜて、最後の発言の新しい順）
 * @property isLoading 最初の読み込み中か（開いた瞬間に見張りが始まるので true 始まり。Step 31 と同じ）
 * @property errorMessage 読めなかったときの一言
 */
data class ChatListUiState(
    // TODO(51-H-6) トークの行。〔型〕は「すぐ上の ChatListRow の並び」、最初は空の並び
    //   49-E-1 の val rooms: List<Calendar> = emptyList() と同じ形。< > の中の〔型〕と名前が変わる
    val rows: List<ChatListRow> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)
