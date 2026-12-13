package com.example.kotonowa.presentation.calendar

import com.example.kotonowa.domain.model.MemberRole
import com.example.kotonowa.domain.model.linkedCopyId
import com.example.kotonowa.domain.repository.CalendarRepository
import com.example.kotonowa.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.first

/**
 * 予定を入れられるカレンダー 1 つ（Step 55。詳細画面の小窓と、作成・編集画面のチェックの両方で使う）。
 *
 * @property calendarId 入れ先のカレンダー（マイカレンダーなら自分の uid）
 * @property name 名前（「マイカレンダー」「school」）
 * @property alreadyLinked もうこのカレンダーに写しが入っているか（写しの id を 1 回読んで分かる）
 */
data class LinkTarget(
    val calendarId: String,
    val name: String,
    val alreadyLinked: Boolean,
)

/**
 * 予定を入れられるカレンダーを集める（Step 55。Claude が書いた。55-C の詳細画面から 55-D で引っ越し）。
 *
 * 候補は「自分が書き込めるカレンダー」（マイカレンダー・自分がオーナー／編集者の共有カレンダー）から、元のカレンダーを除いたもの。
 * 名簿は 1 つずつ 1 回だけ読む（first()。grammar §2-(158)）。
 * それぞれ、写しの id（linkedCopyId）を 1 回読んで、もう入っているかを調べる（ルールは「まだ無い書類の 1 件読み」を許している）。
 *
 * 2 つの画面の頭脳が同じものを使うので、どちらの頭脳にも属さない関数にした（窓口は引数で受け取る）。
 *
 * @param originalId 元の予定の id。まだ保存していない（作成画面）なら null で、どれも「入っていない」
 * @param originalCalendarId 元のカレンダー（候補から除く）
 */
/**
 * 自分が書き込めるカレンダー（マイカレンダー＋自分がオーナー／編集者の共有カレンダー）の id と名前（Step 55。Claude が書いた）。
 * 入れ先の候補（findLinkTargets）と、写しのタスクの完了を押せるか（55-F）の両方で使う。名簿は 1 つずつ 1 回だけ読む
 */
suspend fun findWritableCalendars(
    calendarRepository: CalendarRepository,
    myUid: String,
): List<Pair<String, String>> {
    val sharedCalendars = calendarRepository.observeMyCalendars(myUid).first()
    val writableShared = sharedCalendars.filter { calendar ->
        val members = runCatching { calendarRepository.observeMembers(calendar.id).first() }.getOrDefault(emptyList())
        val myRole = members.firstOrNull { member -> member.uid == myUid }?.role
        myRole == MemberRole.OWNER || myRole == MemberRole.EDITOR   // 55-C-2 でユーザーが書いた式
    }
    return listOf(myUid to "マイカレンダー") + writableShared.map { calendar -> calendar.id to calendar.name }
}

suspend fun findLinkTargets(
    calendarRepository: CalendarRepository,
    scheduleRepository: ScheduleRepository,
    myUid: String,
    originalId: String?,
    originalCalendarId: String,
): List<LinkTarget> {
    val candidates = findWritableCalendars(calendarRepository, myUid)
        .filter { (calendarId, _) -> calendarId != originalCalendarId }

    return candidates.map { (calendarId, name) ->
        val alreadyLinked = originalId != null &&
            scheduleRepository.getItem(linkedCopyId(originalId, calendarId)).isSuccess
        LinkTarget(calendarId, name, alreadyLinked)
    }
}
