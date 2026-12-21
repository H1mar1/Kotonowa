package com.example.kotonowa.presentation.calendarlist.members

import com.example.kotonowa.domain.model.MemberRole

/**
 * メンバー画面に出す 1 行ぶん。「名簿の 1 行（CalendarMember）」と「名刺（User）」を合体させた形。
 *
 * 名簿には uid と肩書きしか無く、名前は名刺にある（Step 27 / 34-A）。
 * 画面が 2 つを突き合わせなくて済むよう、頭脳（[MemberListViewModel]）が合体させてから渡す。
 * joinedAt / invitedBy は今は画面に出さないので持たない。
 */
data class MemberItem(
    val uid: String,       // その人の uid。ロール変更・外すときに「誰を」の指定に使う
    val name: String,      // 画面に出す名前（名刺の表示名 → メール → 「名前未登録」の順で決める）
    val role: MemberRole,  // その人の肩書き
    // Step 51-G：この行が自分か。自分の行には［メッセージ］を出さない（自分とは DM できない）。
    //   画面は uid を比べず、頭脳が決めた「はい／いいえ」を見るだけ（Step 38 の canEdit と同じ分担）
    val isMe: Boolean,
    // Step 74：行の左に出すその人のアイコン（名簿の行に写してある。Step 58〜60）
    val photoUrl: String? = null,
    val iconEmoji: String? = null,
    val iconColor: String? = null,
)

/**
 * メンバー画面の「今の状態」。お手本は同じフォルダの上の `CalendarListUiState`。
 */
data class MemberListUiState(
    // TODO(34-C-1) 名簿の行の並び。型は「MemberItem のリスト」、最初は空っぽ（CalendarListUiState の calendars と同じ形）
    val members: List<MemberItem> = emptyList(),

    // TODO(34-C-1) 自分がこのカレンダーのオーナーか。最初は「いいえ」。名簿が届いてから頭脳が決める
    val isOwner: Boolean = false,

    // TODO(34-C-1) 開いた瞬間に名簿の読み込みが始まる。最初は読み込み中か？（Step 18-B / 31 と同じ考え方）
    val isLoading: Boolean = true,

    // Step 59：画面の上に出すグループ（＝このカレンダー）の名前とアイコン（Claude が書いた）
    val groupName: String = "",
    val groupColor: String? = null,
    val groupPhotoUrl: String? = null,
    val groupIconEmoji: String? = null,

    // Step 59：グループの名前・アイコンを変えてよいか（オーナーか編集者）。［編集］を出す条件
    val canEditGroup: Boolean = false,

    val errorMessage: String? = null,

    // ---- 35-D-2：招待の入力欄 ----------------------------------------------

    // TODO(35-D-2-1) 招待するメールアドレスの入力欄。型は文字、最初は空の文字（ScheduleEditUiState の title と同じ）
    val inviteEmail: String = "",

    // TODO(35-D-2-1) 承認したあとの肩書き。型は MemberRole、最初は閲覧者（いちばん弱い肩書きから始める）
    val inviteRole: MemberRole = MemberRole.VIEWER,

    // TODO(35-D-2-1) 送っている途中か。最初は「いいえ」（二度押し防止。ScheduleEditUiState の isSaving と同じ）
    val isInviting: Boolean = false,

    // 招待の結果を入力欄の下に出す一言（「招待を送りました」「見つかりません」など）。無ければ null。
    // errorMessage と分けるのは、成功の知らせも出すため（赤い文字のエラー欄に「送りました」は出したくない）
    val inviteMessage: String? = null,

    // ---- 51-G：DM を開く ----------------------------------------------------

    // TODO(51-G-2) ［メッセージ］を押して、部屋を開いている途中の相手の uid。最初は「無し」
    //   押した 1 行のボタンだけ止めるため、Boolean ではなく「誰の」を持つ（Step 36-E の processingInviteId と同じ考え方）
    val openingDmUid: String? = null,

    // TODO(51-G-2) 開けた DM の部屋の id。最初は「無し」
    //   入ったら画面が DM のトーク画面へ移り、すぐ null に戻す「1 回きりの合図」（Step 17-E-4 の isSaved と同じ役）
    val openedChatId: String? = null,
)
