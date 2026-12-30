package com.example.kotonowa

import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.presentation.calendar.layoutDay
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Step 85：時間割で、重なった予定を横の列に割り振る係（layoutDay）のテスト（Claude）。
 * 端末の時計の場所に左右されないよう、時刻は東京で作って東京で並べる
 */
class TimeGridLayoutTest {

    private val zone = ZoneId.of("Asia/Tokyo")
    private val day = LocalDate.of(2026, 12, 30)

    private fun event(id: String, start: String, end: String) = ScheduleItem.Event(
        id = id,
        calendarId = "cal",
        title = id,
        description = null,
        createdBy = "me",
        updatedAt = day.atStartOfDay(zone).toInstant(),
        startAt = day.atTime(LocalTime.parse(start)).atZone(zone).toInstant(),
        endAt = day.atTime(LocalTime.parse(end)).atZone(zone).toInstant(),
        allDay = false,
    )

    @Test
    fun 重ならない予定は1列ずつ() {
        val placed = layoutDay(listOf(event("A", "10:00", "11:00"), event("B", "11:00", "12:00")), day, zone)
        assertEquals(listOf(0, 0), placed.map { it.lane })
        assertEquals(listOf(1, 1), placed.map { it.lanes })
    }

    @Test
    fun 重なった予定は横に分ける() {
        val placed = layoutDay(listOf(event("A", "10:00", "11:00"), event("B", "10:30", "11:30")), day, zone)
        assertEquals(listOf("A" to 0, "B" to 1), placed.map { it.event.id to it.lane })
        assertEquals(listOf(2, 2), placed.map { it.lanes })
        assertEquals(10 * 60 + 30, placed[1].startMinute)
    }

    @Test
    fun 空いた列は使い回す() {
        // A と B が重なり、C は A の後（B とは重なる）→ C は A の空いた列 0 に入り、全員 2 列
        val placed = layoutDay(
            listOf(event("A", "10:00", "11:00"), event("B", "10:30", "12:00"), event("C", "11:00", "11:30")),
            day, zone,
        )
        assertEquals(listOf(0, 1, 0), placed.map { it.lane })
        assertEquals(listOf(2, 2, 2), placed.map { it.lanes })
    }
}
