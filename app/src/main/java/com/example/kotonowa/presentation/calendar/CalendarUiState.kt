package com.example.kotonowa.presentation.calendar

import com.example.kotonowa.domain.model.Calendar
import com.example.kotonowa.domain.model.ScheduleItem
import java.time.LocalDate
import java.time.YearMonth

/**
 * カレンダー画面の「今の状態」をまとめて表したもの。
 *
 * 画面（Composable）はこの箱だけを見て描く。
 * 中身を書き換えるのは CalendarViewModel の仕事。
 */
data class CalendarUiState(

    val items: List<ScheduleItem> = emptyList(),

    /**
     * Step 65：日付 → その日の升目に出す印（早い順に 3 つまで）の表。予定の無い日は表に載らない。
     * Step 23 の datesWithItems（予定のある日の Set）を置き換えた（Claude）。
     */
    val marksByDate: Map<LocalDate, List<String>> = emptyMap(),

    /** Step 66：日付 → その日が期限のタスクの量。タスクの無い日は表に載らない（Claude） */
    val taskLoadsByDate: Map<LocalDate, TaskLoad> = emptyMap(),

    val currentMonth: YearMonth=YearMonth.now(),

    val selectedDate: LocalDate= LocalDate.now(),

    /** Step 85：月・週・日のどの表示か（上の切り替えボタン）。最初は月 */
    val viewMode: CalendarViewMode = CalendarViewMode.MONTH,

    /** 今表示しているカレンダーの名前。上のバーに出す。掲示板が白紙のときは個人（Step 33-C）。 */
    val calendarName: String = "マイカレンダー",

    /**
     * 今表示しているカレンダーの id。マイカレンダー（掲示板が白紙）なら null。
     * ▼ のメニューで、どの行に ✓ を付けるかの判定に使う（Step 33-H）。
     */
    val selectedCalendarId: String? = null,

    /** 自分が入っている共有カレンダー。▼ のメニューに並べる（Step 33-H）。 */
    val calendars: List<Calendar> = emptyList(),

    /** ▼ のメニューが開いているか。部品は自分で開かないので、ここに持つ（grammar §3-(107)）。 */
    val isCalendarMenuOpen: Boolean = false,

    /**
     * 自分宛て・返事待ちの招待状の数（Step 36-D）。
     * 1 以上なら ▼ の角に赤い点、メニューに「届いた招待（n）」を出す。
     * 点と行が**同じ 1 つの数字**を見るので、「点はあるのにメニューに無い」という食い違いが起きない。
     */
    // TODO(36-D-1) 型は整数（Int）、最初は 0 件
    val pendingInviteCount: Int = 0,

    /**
     * メールアドレスの持ち主確認が済んでいるか（Step 39）。
     * 未確認だと招待を読めず件数が 0 に見えるので、▼ メニューに「届いた招待（要メール確認）」の入口を出すために使う。
     */
    val isEmailVerified: Boolean = true,

    /**
     * 今表示しているカレンダーの予定・タスクを書き換えてよいか（Step 38）。
     * マイカレンダー・オーナー・編集者なら「はい」、閲覧者なら「いいえ」。
     * 「いいえ」のとき、画面は「＋」を出さず、完了チェックを灰色にし、名前の下に「閲覧のみ」と出す。
     */
    // TODO(38-A-1) 型は「はい／いいえ」、最初は「はい」（アプリはマイカレンダーから始まるため）
    val canEdit: Boolean = true,

    /**
     * Step 55-F：自分が書き込めるカレンダーの id（マイカレンダー＋オーナー／編集者の共有カレンダー。Claude が書いた）。
     * 写しのタスクのチェックは、元のカレンダー（linkedCalendarId）がここに入っているときだけ押せる
     */
    val editableCalendarIds: Set<String> = emptySet(),

    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

/** Step 85：カレンダーの表示の種類（Claude） */
enum class CalendarViewMode(val label: String) {
    MONTH("月"),
    WEEK("週"),
    DAY("日"),
}
