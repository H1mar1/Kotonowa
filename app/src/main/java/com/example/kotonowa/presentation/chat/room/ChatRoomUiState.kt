package com.example.kotonowa.presentation.chat.room

import com.example.kotonowa.domain.model.ChatProfile
import com.example.kotonowa.domain.model.ChatAttachment
import com.example.kotonowa.domain.model.ChatMessage

/**
 * トーク画面の状態（Step 49-D）。画面はこれを見て描くだけ。
 *
 * @property title 上のバーに出す名前（グループならカレンダー名）
 * @property messages 発言の並び（古い順。下ほど新しい）
 * @property myUid 自分の uid。発言が自分のものか（右に寄せるか）を画面が判定するため
 * @property input 入力欄の今の文字（状態ホイスティング。§3-(76)）
 * @property isSending 送っている途中か（二度押し防止・送信ボタンを押せなくする）
 * @property isLoading 最初の読み込み中か（開いた瞬間に見張りが始まるので true 始まり。Step 18-B と同じ）
 * @property errorMessage 送れなかった・読めなかったときの一言
 * @property deleteTarget 「消しますか？」と確認中の発言（Step 50）。null ならダイアログを出さない
 * @property isDeleting 消している途中か（［消す］の二度押し防止）
 * @property isPickerOpen 📎 の「貼る予定を選ぶ」一覧を開いているか（Step 53-F）
 * @property isPickerLoading その一覧を読み込んでいる途中か
 * @property pickerCandidates 一覧に並べる、貼れる予定（今日から 60 日・近い順）
 * @property pendingAttachment 次の発言に貼る予定（Step 53-E）。入力欄の上に札として出る。null なら何も貼らない
 */
data class ChatRoomUiState(
    val title: String = "",
    // TODO(49-D-1) 発言の並び。型は ChatMessage の並び、最初は空の並び（TaskListUiState の rows と同じ形）
    val messages: List<ChatMessage> = emptyList(),
    val myUid: String? = null,
    // Step 60：uid → その人の今の名前とアイコン（グループ＝名簿の行、DM＝部屋の memberNames・memberIcons）。
    //   発言の横に出す。表に無い人（抜けた人など）は、発言に写した名前（senderName）と頭文字で出す
    val profiles: Map<String, ChatProfile> = emptyMap(),
    // TODO(49-D-2) 入力欄の文字。最初は何も打っていない（空の文字）
    val input: String = "",
    val isSending: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    // TODO(50-C-1) 確認中の発言。型は「発言 1 つ、または無し」、最初は無し
    //   （詳細画面の item や、招待一覧の processingInviteId と同じ「? 付きの型 = null」の形）
    val deleteTarget: ChatMessage? = null,
    val isDeleting: Boolean = false,
    // TODO(53-E-1) 次の発言に貼る予定の写し。型は「写し 1 つ、または無し」、最初は無し
    //   すぐ上の deleteTarget と同じ「? 付きの型 = null」の形（〔型〕は 53-A で作った ChatAttachment）
    val pendingAttachment: ChatAttachment? = null,
    // TODO(53-F-1) 📎 の一覧を開いているか。はい／いいえで、最初は閉じている
    //   すぐ上の isDeleting と同じ形
    val isPickerOpen: Boolean = false,
    val isPickerLoading: Boolean = false,
    val pickerCandidates: List<AttachCandidate> = emptyList(),
)

/**
 * 📎 の一覧の 1 行（Step 53-F。Claude が書いた）。
 *
 * 予定そのもの（ScheduleItem）ではなく、貼るときの写し（ChatAttachment）で持つ。
 * 選んだらそのまま setAttachment に渡せて、行の見た目も吹き出しのカードと同じ道具（toCardWhenText）で描ける。
 *
 * @property attachment 貼るときの写し
 * @property calendarName どのカレンダーの予定か（「school」「マイカレンダー」）
 */
data class AttachCandidate(
    val attachment: ChatAttachment,
    val calendarName: String,
)
