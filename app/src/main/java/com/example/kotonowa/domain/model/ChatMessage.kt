package com.example.kotonowa.domain.model

import java.time.Instant

/**
 * チャットの発言 1 つ（Phase 5 / Step 49）。
 *
 * Firestore の `calendars/{calendarId}/messages/{messageId}` に対応する（要件定義書 §3.6・§4）。
 * ③ の DM でも同じ形を使う（置き場所が `directChats/{chatId}/messages` に変わるだけ）。
 * ⑤（Step 53）で、貼った予定の写し attachment を足した。
 */
data class ChatMessage(
    //  id         … この発言の ID（書類の住所）
    //  senderUid  … 送った人の uid。「自分の発言か」（右寄せにする・② で消せる）の判定に使う
    //  senderName … 送った人の名前。送った時点の名前を写しておく（名簿の行と同じ考え方。他人の名刺は読めない）
    //  text       … 本文
    //  createdAt  … 送った時刻。並び順と、吹き出しの横の「15:04」に使う
    val id: String,
    // TODO(49-A-1) 上の説明を見て、残り 4 つの型を埋める（uid・名前・本文は文字、時刻は Invite の createdAt と同じ型）
    val senderUid: String,
    val senderName: String,
    val text: String,
    val createdAt: Instant,
    // Step 53：貼った予定（無ければ null）。ほとんどの発言には無いので、既定値を null にしておく
    //   （Preview などで ChatMessage を作っている所を直さずに済む。代わりに、読み込み（53-B）で入れ忘れてもビルドは止めてくれない）
    // TODO(53-A-2) 〔型〕：すぐ上で作った ChatAttachment の、「無いかもしれない」版（§4-⑯ の ?）
    val attachment: ChatAttachment? = null,
)
