package com.example.kotonowa.domain.repository

import java.time.Instant
import kotlinx.coroutines.flow.Flow

/**
 * 「どのトークを、いつまで読んだか」の窓口（Phase 5 ④ 未読の印。Step 52）。
 *
 * 自分の名刺（users/{uid}）の lastReadAt に、「トークの見出し（ChatRoomId.readKey）→ 最後に読んだ時刻」の表を 1 つ持つ
 * （2026-12-01 にユーザーが選択。Step 45 の mutedCalendarIds と同じ置き場所）。
 * 名刺は本人しか読み書きできない（Step 46）ので、ルールを変えずに済み、他人からも見えない。
 * トークの最後の発言の時刻（lastMessageAt。51-E）がこれより新しければ「未読」。
 */
interface ChatReadRepository {

    /**
     * 最後に読んだ時刻の表を見張る。見出しは ChatRoomId.readKey、値はその時刻。
     * 一度も開いていないトークは表に無い。
     */
    // TODO(52-A-2) 戻り値の〔型〕：「文字 → Instant」の表（Map<String, Instant>）が流れてくる管
    //   NotificationSettingRepository の observeMutedCalendarIds(uid: String): Flow<Set<String>> と同じ形。< > の中の〔型〕だけ違う
    fun observeLastReadAt(myUid: String): Flow<Map<String, Instant>>

    /**
     * そのトークを「今、読んだ」と記録する（時刻はサーバーの時計。Step 49 の createdAt と同じ）。
     * トーク画面が開いている間、新しい発言が届くたびに呼ぶ（52-B）。
     */
    // TODO(52-A-3) 戻り値の〔型〕：成功／失敗だけ分かる封筒（中身は何も無い）
    //   NotificationSettingRepository の setCalendarMuted(…): Result<Unit> と同じ
    suspend fun markRead(myUid: String, readKey: String): Result<Unit>
}
