package com.example.kotonowa.domain.model

import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * 予定（Event）とタスク（Task）を統一して扱うための型。
 *
 * Firestore 側は 1 つの `events` コレクションに両方を入れ、`type` フィールドで見分ける。
 * Kotlin 側では sealed class で型そのものを分けるので、`type` は持たない
 * （data 層で保存する直前に付ける）。
 *
 * 日時はすべて Instant（世界共通の時刻の一点）で持つ。
 * 表示するときだけ端末のタイムゾーンを当てて変換する。
 */
sealed class ScheduleItem {

    abstract val id: String
    abstract val calendarId: String
    abstract val title: String
    abstract val description: String?
    abstract val createdBy: String
    abstract val reminderMinutesBefore: Int?
    abstract val updatedAt: Instant

    /**
     * Step 55：ほかのカレンダーに入れた「写し」なら、元の予定の id（ふつうの予定なら null）。
     * 元が直されると、サーバーの関数がこの印を頼りに写しへ書き写す。
     */
    abstract val linkedFrom: String?

    /** Step 55：写しなら、元の予定が入っているカレンダーの id（ふつうの予定なら null）。完了を押せるか（元で書き込めるか）を調べるのに使う */
    abstract val linkedCalendarId: String?

    /**
     * Step 82：非公開か。true なら、作った本人（createdBy）だけが見られる。共有カレンダーの中でだけ意味がある
     * （マイカレンダーはもともと本人しか見られない）。
     */
    // TODO(82-A-1) 非公開かどうかの項目。名前は isPrivate、中身は「はい／いいえ」
    //   お手本：すぐ上の abstract val linkedCalendarId: String?（親は「中身はこの型です」と約束するだけ。値も既定値も書かない）
    abstract val isPrivate: Boolean

    /**
     * 予定。開始と終了の時刻を持つ。
     */
    data class Event(
        override val id: String,

        override val calendarId: String,
        override val title: String,
        override val description: String?,
        override val createdBy: String,
        override val reminderMinutesBefore: Int?,
        override val updatedAt: Instant,

        val startAt: Instant,
        val endAt: Instant,
        val allDay: Boolean,

        // Step 65：升目に出す印（絵文字 1 つ）。null ＝ 選んでいない（升目には「●」を出す）
        // TODO(65-A-1) 印の項目。名前は mark、中身は「文字、または無し」、既定値は null
        //   お手本：すぐ下の linkedFrom の 1 行。ただし override は付けない（親の ScheduleItem には無い、Event だけの項目。上の allDay と同じ）
        val mark: String? =null,

        // Step 81：予定の場所。null ＝ 場所を入れていない
        // TODO(81-B-2) 場所の項目。名前は place、中身は「Place、または無し」、既定値は null
        //   お手本：すぐ上の mark の 1 行（〔型〕が String? から Place? に変わるだけ）
        val place: Place? = null,

        // Step 55：写しの印（Claude が書いた。下の Task のお手本）。既定値 null ＝ ふつうの予定。
        //   既定値があるので、今までの Event(…) の呼び出し（作成画面・Preview など）は書き換えなくてよい
        override val linkedFrom: String? = null,
        override val linkedCalendarId: String? = null,

        // Step 82：非公開か（Claude が書いた。下の Task のお手本）。既定値 false ＝ 公開。
        //   既定値があるので、今までの Event(…) の呼び出しは書き換えなくてよい
        override val isPrivate: Boolean = false,

        ) : ScheduleItem()

    /**
     * タスク。期限（1 点）と完了状態を持つ。
     */
    data class Task(
        override val id: String,

        override val calendarId: String,
        override val title: String,
        override val description: String?,
        override val createdBy: String,
        override val reminderMinutesBefore: Int?,
        override val updatedAt: Instant,

        val dueAt: Instant,
        val isCompleted: Boolean,

        // TODO(55-A-1) 写しの印 2 つ。すぐ上の Event に Claude が書いた 2 行と同じ（override・? 付きの文字・既定値 null）
        override val linkedFrom: String? = null,
        override val linkedCalendarId: String? = null,

        // TODO(82-A-2) 非公開かの項目。すぐ上の Event に Claude が書いた 1 行と同じ（override・はい／いいえ・既定値 false）
        override val isPrivate: Boolean = false,

        ) : ScheduleItem()
}

/**
 * 写しの id（Step 55）。「元の id」_「入れ先のカレンダー id」。
 * 決め打ちにしておくと、同じカレンダーに 2 回入れても写しが 2 つにならず、
 * 「このカレンダーにもう入っているか」は、この id を 1 回読めば分かる（要件定義書「つながった予定」）。
 */
fun linkedCopyId(originalId: String, destCalendarId: String): String = "${originalId}_$destCalendarId"

/**
 * Step 56：リマインダーを鳴らしたい時刻。予定は開始、タスクは期限から「○分前」を引く。
 * リマインダーなし（reminderMinutesBefore が null）なら null。
 * 予約する係（ReminderSchedulerImpl）と、鳴る直前に確かめる係（ReminderWorker）の両方が使う。
 */
fun ScheduleItem.reminderAt(): Instant? {
    // TODO(56-B-3) 「何分前か」〔箱〕reminderMinutesBefore を取り出す。null（通知なし）なら、答え null で終わる
    //   お手本（ReminderSchedulerImpl に前あった行）：val minutesBefore = item.reminderMinutesBefore ?: return cancel(item.id)
    //   ここは ScheduleItem 自身の中なので item. は要らない（grammar §4-㊲）
    val minutesBefore = reminderMinutesBefore ?: return null
    val baseAt = when (this) {
        is ScheduleItem.Event -> startAt
        is ScheduleItem.Task -> dueAt
    }
    // TODO(56-B-4) 基準の時刻〔箱〕baseAt から minutesBefore 分を引いた時刻を答えにする
    //   お手本（ReminderSchedulerImpl に前あった行）：val notifyAt = baseAt.minus(minutesBefore.toLong(), ChronoUnit.MINUTES)
    return baseAt.minus(minutesBefore.toLong(), ChronoUnit.MINUTES)
}

/**
 * この予定から、入れ先のカレンダーに置く写しを作る（Step 55）。
 *
 * 写しから入れた場合も、つながる先は**元**にする（写しの写しを作らない）。だから印は
 * 「自分が写しなら、自分の印（元）をそのまま／ふつうの予定なら、自分自身」を指す。
 *
 * @param destCalendarId 入れ先のカレンダー
 * @param myUid 入れた人（写しの createdBy）
 * @param reminderMinutesBefore 写しのリマインダー（入れるときに選ぶ。元からは写さない）
 */
fun ScheduleItem.toLinkedCopy(destCalendarId: String, myUid: String, reminderMinutesBefore: Int?): ScheduleItem {
    // TODO(55-A-4) 元の id：自分が写しなら印の linkedFrom、そうでなければ自分の id（「〜が無ければ」は ?:。§1 の ?: ）
    //   お手本は 33-C の calendarId = calendar?.id ?: uid（左が null なら右）
    val originalId = linkedFrom ?: id
    // 元のカレンダー：上と同じ考え方（Claude が書いた。55-A-4 のお手本）
    val originalCalendarId = linkedCalendarId ?: calendarId
    val now = Instant.now()

    return when (this) {
        // copy()（grammar §7-㉗）で、書いた項目だけ入れ替えた新しい予定を作る。題名・日時・メモはそのまま
        is ScheduleItem.Event -> copy(
            id = linkedCopyId(originalId, destCalendarId),
            calendarId = destCalendarId,
            createdBy = myUid,
            reminderMinutesBefore = reminderMinutesBefore,
            updatedAt = now,
            linkedFrom = originalId,
            linkedCalendarId = originalCalendarId,
        )
        // TODO(55-A-5) タスクの枝。すぐ上の Event の枝と同じ 7 行（Task の copy() にも同じ名前の項目がある）
        is ScheduleItem.Task -> copy(
            id = linkedCopyId(originalId, destCalendarId),
            calendarId = destCalendarId,
            createdBy = myUid,
            reminderMinutesBefore = reminderMinutesBefore,
            updatedAt = now,
            linkedFrom = originalId,
            linkedCalendarId = originalCalendarId,
        )
    }
}

/**
 * 写しで入力した中身を、元の予定に当てはめたものを作る（Step 55-E。「元の予定も書き換えますか？」→ はい）。
 *
 * 中身（題名・メモ・日時・終日・期限・完了）は this（写しの入力）から、
 * 「どの予定か」（id・置き場所・作った人・元のリマインダー）は original から取る。元なので印は無し（null）。
 */
fun ScheduleItem.toOriginalOf(original: ScheduleItem): ScheduleItem = when (this) {
    is ScheduleItem.Event -> copy(
        id = original.id,
        calendarId = original.calendarId,
        createdBy = original.createdBy,
        reminderMinutesBefore = original.reminderMinutesBefore,
        linkedFrom = null,
        linkedCalendarId = null,
    )
    // TODO(55-E-5) タスクの枝。すぐ上の Event の枝と同じ 6 行（Task の copy() にも同じ名前の項目がある。55-A-5 と同じ考え方）
    is ScheduleItem.Task -> copy(
        id = original.id,
        calendarId = original.calendarId,
        createdBy = original.createdBy,
        reminderMinutesBefore = original.reminderMinutesBefore,
        linkedFrom = null,
        linkedCalendarId = null,
    )
}

/**
 * つながりを切った予定を作る（Step 55-E。「元の予定も書き換えますか？」→ いいえ。Claude が書いた）。
 * 印を 2 つとも消すだけで、ほかはそのまま。保存すると、ふつうの予定になる（以後、元を直しても書き写されない）
 */
fun ScheduleItem.withoutLink(): ScheduleItem = when (this) {
    is ScheduleItem.Event -> copy(linkedFrom = null, linkedCalendarId = null)
    is ScheduleItem.Task -> copy(linkedFrom = null, linkedCalendarId = null)
}
