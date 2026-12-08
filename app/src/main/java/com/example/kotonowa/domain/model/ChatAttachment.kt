package com.example.kotonowa.domain.model

import java.time.Instant

/**
 * 発言に貼った予定・タスク（Phase 5 ⑤ / Step 53）。
 *
 * 予定そのものではなく、**貼った時点の写し**（要件定義書 §3.6。2026-12-08 にユーザーが選択）。
 * senderName と同じ考え方で、トークを開くたびに予定を 1 件ずつ読みに行かずに、吹き出しのカードを描ける。
 * あとで予定が編集・削除されても、カードは貼った時のまま。押したときだけ itemId で本物の詳細画面を開く。
 *
 * ScheduleItem（Event / Task）をそのまま持たせないのは、カードに要るのが一部だけで、
 * メモ（description）などカードに出さない中身まで、詳細を読めない人の目に入る場所（発言）へ写さないため。
 */
data class ChatAttachment(
    //  itemId     … 貼った予定の id。押したら Routes.scheduleDetail(itemId) で詳細画面へ
    //  calendarId … その予定が入っているカレンダーの id。ルールで「読む人全員が開けるか」を確かめるのに使う（マイカレンダーなら貼った人の uid）
    //  title      … 題名の写し
    //  isTask     … タスクなら true、予定なら false（カードの「予定」「タスク」のラベル。ScheduleItemType は presentation の型なので domain からは使えない）
    //  at         … 予定なら開始、タスクなら期限の時刻（カードの日時）
    //  allDay     … 終日の予定か（日時を「8/14(金) 終日」と出すため。タスクはいつも false）
    // TODO(53-A-1) 上の説明を見て、6 つの〔型〕を埋める
    //   id・名前のような文字は String、はい／いいえは Boolean、時刻は ChatMessage の createdAt と同じ〔型〕
    val itemId: String,
    val calendarId: String,
    val title: String,
    val isTask: Boolean,
    val at: Instant,
    val allDay: Boolean,
)

/**
 * 予定・タスクから、発言に貼る写しを作る（Step 53-F）。📎 の一覧と、53-G の［トークに貼る］の両方で使う。
 *
 * when で Event / Task を分ける（sealed なので枝を書き漏らすとビルドで止まる。Step 19-C の逆詰め替えと同じ）。
 * Event の枝は Claude が書いた。Task の枝のお手本。
 */
fun ScheduleItem.toChatAttachment(): ChatAttachment = when (this) {
    is ScheduleItem.Event -> ChatAttachment(
        itemId = id,
        calendarId = calendarId,
        title = title,
        isTask = false,
        at = startAt,      // 予定は開始の時刻
        allDay = allDay,
    )
    // TODO(53-F-6) タスクの枝。すぐ上の Event の枝と同じ形で、違うのは 3 か所だけ
    //   isTask は「はい」、at は期限（Task の dueAt）、allDay はタスクにはないので いつも「いいえ」
    is ScheduleItem.Task -> ChatAttachment(
        itemId = id,
        calendarId = calendarId,
        title = title,
        isTask = true,
        at = dueAt,
        allDay = false,
    )
}
