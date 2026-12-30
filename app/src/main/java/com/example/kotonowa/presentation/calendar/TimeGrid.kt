package com.example.kotonowa.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.ui.theme.saturday
import com.example.kotonowa.ui.theme.sunday
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** 1 時間ぶんの高さ */
private val HOUR_HEIGHT = 48.dp

/** 左の時刻の列の幅 */
private val LABEL_WIDTH = 44.dp

/** 上の「終日」の段に、1 日あたり何件まで出すか（それより多ければ「+n」） */
private const val MAX_TOP_ITEMS = 3

private val WEEKDAY_LABELS = listOf("日", "月", "火", "水", "木", "金", "土")

/**
 * Step 85：週・日の時間割（Claude）。縦が 0〜24 時、横が日付（週なら 7 列、日なら 1 列）。
 *
 * - 時刻のある予定は、その時間の長さの帯。重なった予定は横に分けて並べる
 * - 終日の予定とタスクは、上の「終日」の段に並べる（タスクは期限が一点なので帯にしない）
 * - 帯を押す＝詳細、長押し＝すばやく編集（Step 84）、空いている所を長押し＝その時刻から 1 時間の予定を作る
 *
 * @param days 並べる日付（週なら日曜からの 7 日、日なら 1 日）
 * @param canCreate 空いている所の長押しで作ってよいか（閲覧者は「いいえ」）
 * @param onDayClick 上の日付が押されたとき（週表示なら、その日の日表示へ）
 */
@Composable
internal fun TimeGrid(
    days: List<LocalDate>,
    items: List<ScheduleItem>,
    selectedDate: LocalDate,
    canCreate: Boolean,
    onDayClick: (LocalDate) -> Unit,
    onItemClick: (ScheduleItem) -> Unit,
    onItemLongClick: (ScheduleItem) -> Unit,
    onEmptyLongClick: (LocalDate, LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()

    // 時刻のある予定は始まる日に、終日の予定とタスクは上の段に分ける
    val timed: Map<LocalDate, List<ScheduleItem.Event>> = items
        .filterIsInstance<ScheduleItem.Event>()
        .filter { event -> !event.allDay }
        .groupBy { event -> event.startAt.atZone(zone).toLocalDate() }
    val top: Map<LocalDate, List<ScheduleItem>> = items
        .filter { item -> item is ScheduleItem.Task || (item is ScheduleItem.Event && item.allDay) }
        .groupBy { item ->
            when (item) {
                is ScheduleItem.Event -> item.startAt
                is ScheduleItem.Task -> item.dueAt
            }.atZone(zone).toLocalDate()
        }

    Column(modifier = modifier) {
        // ---- 日付の見出し ----
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.width(LABEL_WIDTH))
            days.forEach { day ->
                DayHeader(
                    day = day,
                    isToday = day == today,
                    isSelected = day == selectedDate && days.size > 1,
                    onClick = { onDayClick(day) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // ---- 終日の予定とタスクの段（1 件も無ければ出さない） ----
        if (days.any { day -> !top[day].isNullOrEmpty() }) {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text(
                    "終日",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(LABEL_WIDTH).padding(end = 4.dp, top = 2.dp),
                )
                days.forEach { day ->
                    val dayTop = top[day].orEmpty()
                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 1.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        dayTop.take(MAX_TOP_ITEMS).forEach { item ->
                            TopChip(item, { onItemClick(item) }, { onItemLongClick(item) })
                        }
                        if (dayTop.size > MAX_TOP_ITEMS) {
                            Text(
                                "+${dayTop.size - MAX_TOP_ITEMS}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.clickable { onDayClick(day) }.padding(start = 2.dp),
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider()

        // ---- 時間割の本体（縦にスクロール） ----
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        // 開いたとき、朝 7 時あたりから見えるようにする（0 時からだと、毎回下へ動かす手間がかかる）
        LaunchedEffect(Unit) {
            scroll.scrollTo(with(density) { (HOUR_HEIGHT * 7).roundToPx() })
        }
        Row(modifier = Modifier.weight(1f).verticalScroll(scroll)) {
            // 左の時刻（線の高さに文字の真ん中が来るよう、少し上へずらす）
            Column(modifier = Modifier.width(LABEL_WIDTH)) {
                (0 until 24).forEach { hour ->
                    Box(modifier = Modifier.height(HOUR_HEIGHT).fillMaxWidth()) {
                        if (hour > 0) {
                            Text(
                                "$hour:00",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(y = (-7).dp)
                                    .padding(end = 4.dp),
                            )
                        }
                    }
                }
            }
            days.forEach { day ->
                DayColumn(
                    day = day,
                    events = timed[day].orEmpty(),
                    zone = zone,
                    isToday = day == today,
                    canCreate = canCreate,
                    onItemClick = onItemClick,
                    onItemLongClick = onItemLongClick,
                    onEmptyLongClick = onEmptyLongClick,
                    modifier = Modifier.weight(1f).height(HOUR_HEIGHT * 24),
                )
            }
        }
    }
}

/** 上の日付 1 つ分（曜日と日にち）。今日は枠線の丸、選択中は塗りつぶしの丸（月の升目と同じ印） */
@Composable
private fun DayHeader(
    day: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val weekdayColor = when (day.dayOfWeek) {
        DayOfWeek.SUNDAY -> MaterialTheme.colorScheme.sunday
        DayOfWeek.SATURDAY -> MaterialTheme.colorScheme.saturday
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
    ) {
        Text(
            WEEKDAY_LABELS[day.dayOfWeek.value % 7],
            style = MaterialTheme.typography.labelSmall,
            color = weekdayColor,
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                    CircleShape,
                )
                .then(
                    if (isToday && !isSelected) {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.primary, CircleShape)
                    } else Modifier
                ),
        ) {
            Text(
                day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/** 上の「終日」の段の 1 件（終日の予定・タスク） */
@Composable
private fun TopChip(item: ScheduleItem, onClick: () -> Unit, onLongClick: () -> Unit) {
    val isDone = item is ScheduleItem.Task && item.isCompleted
    val (background, content) = when {
        isDone -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
        item is ScheduleItem.Task -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    val prefix = when (item) {
        is ScheduleItem.Task -> if (item.isCompleted) "✓" else "□"
        is ScheduleItem.Event -> item.mark ?: ""
    }
    Text(
        text = "$prefix${item.title}",
        style = MaterialTheme.typography.labelSmall,
        color = content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textDecoration = if (isDone) TextDecoration.LineThrough else null,
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(4.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 3.dp, vertical = 1.dp),
    )
}

/** 時間割の 1 日分の列。時刻の線を引き、予定の帯を置く */
@Composable
private fun DayColumn(
    day: LocalDate,
    events: List<ScheduleItem.Event>,
    zone: ZoneId,
    isToday: Boolean,
    canCreate: Boolean,
    onItemClick: (ScheduleItem) -> Unit,
    onItemLongClick: (ScheduleItem) -> Unit,
    onEmptyLongClick: (LocalDate, LocalTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val nowColor = MaterialTheme.colorScheme.error
    BoxWithConstraints(
        modifier = modifier
            // 1 時間ごとの横線と、左の縦線
            .drawBehind {
                val hourPx = HOUR_HEIGHT.toPx()
                for (hour in 1 until 24) {
                    drawLine(lineColor, Offset(0f, hourPx * hour), Offset(size.width, hourPx * hour), strokeWidth = 1f)
                }
                drawLine(lineColor, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = 1f)
            }
            // 空いている所の長押し：押した高さを時刻（時）に直して、その時刻から作る
            .pointerInput(day, canCreate) {
                detectTapGestures(
                    onLongPress = { offset ->
                        if (canCreate) {
                            val hour = (offset.y / HOUR_HEIGHT.toPx()).toInt().coerceIn(0, 23)
                            onEmptyLongClick(day, LocalTime.of(hour, 0))
                        }
                    },
                )
            },
    ) {
        val placedList = layoutDay(events, day, zone)
        placedList.forEach { placed ->
            val laneWidth: Dp = maxWidth / placed.lanes
            val top = HOUR_HEIGHT * (placed.startMinute / 60f)
            val height = (HOUR_HEIGHT * ((placed.endMinute - placed.startMinute) / 60f)).coerceAtLeast(20.dp)
            EventBlock(
                event = placed.event,
                zone = zone,
                onClick = { onItemClick(placed.event) },
                onLongClick = { onItemLongClick(placed.event) },
                modifier = Modifier
                    .offset(x = laneWidth * placed.lane, y = top)
                    .width(laneWidth)
                    .height(height)
                    .padding(1.dp),
            )
        }

        // 今日なら、今の時刻に赤い線
        if (isToday) {
            val now = LocalTime.now()
            val y = HOUR_HEIGHT * ((now.hour * 60 + now.minute) / 60f)
            Box(
                modifier = Modifier
                    .offset(y = y)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(nowColor),
            )
        }
    }
}

/** 予定の帯 1 つ */
@Composable
private fun EventBlock(
    event: ScheduleItem.Event,
    zone: ZoneId,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))   // 帯が小さいとき、文字が帯の外へはみ出さないよう切る
            .background(MaterialTheme.colorScheme.primaryContainer)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 3.dp, vertical = 1.dp),
    ) {
        Text(
            "${event.mark ?: ""}${event.title}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "${event.startAt.atZone(zone).toLocalTime()}〜${event.endAt.atZone(zone).toLocalTime()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

/** 時間割に置く 1 件。何分目から何分目までか、重なりの中の何番目の列か（lane）・全部で何列か（lanes） */
internal data class PlacedEvent(
    val event: ScheduleItem.Event,
    val startMinute: Int,
    val endMinute: Int,
    val lane: Int,
    val lanes: Int,
)

/**
 * 1 日分の予定を、重ならないように列へ割り振る（Claude）。
 *  1. 始まりの早い順に並べる
 *  2. 時間が重なり合う予定どうしを 1 つの「かたまり」にまとめる
 *  3. かたまりの中で、空いている一番左の列に入れていく。かたまりの全員が同じ列の数（いちばん多いとき）で幅を分ける
 * 日をまたぐ予定は、その日の 24 時で切る。短すぎる予定は 15 分ぶんの長さとして扱う
 */
internal fun layoutDay(events: List<ScheduleItem.Event>, day: LocalDate, zone: ZoneId): List<PlacedEvent> {
    val dayStart: Instant = day.atStartOfDay(zone).toInstant()
    fun minuteOf(at: Instant): Int = Duration.between(dayStart, at).toMinutes().toInt().coerceIn(0, 24 * 60)

    val spans = events
        .map { event ->
            val start = minuteOf(event.startAt)
            val end = minuteOf(event.endAt).coerceAtLeast(start + 15).coerceAtMost(24 * 60)
            Triple(event, start, end)
        }
        .sortedWith(compareBy({ it.second }, { it.third }))

    val result = mutableListOf<PlacedEvent>()
    val cluster = mutableListOf<Triple<ScheduleItem.Event, Int, Int>>()
    var clusterEnd = -1

    fun flush() {
        val laneEnds = mutableListOf<Int>()   // 列ごとの「最後に入れた予定の終わり」
        val lanesOf = cluster.map { (_, start, end) ->
            val free = laneEnds.indexOfFirst { laneEnd -> laneEnd <= start }
            if (free >= 0) {
                laneEnds[free] = end
                free
            } else {
                laneEnds.add(end)
                laneEnds.size - 1
            }
        }
        cluster.forEachIndexed { index, (event, start, end) ->
            result.add(PlacedEvent(event, start, end, lanesOf[index], laneEnds.size))
        }
        cluster.clear()
    }

    spans.forEach { span ->
        if (cluster.isNotEmpty() && span.second >= clusterEnd) {
            flush()
            clusterEnd = -1
        }
        cluster.add(span)
        clusterEnd = maxOf(clusterEnd, span.third)
    }
    if (cluster.isNotEmpty()) flush()
    return result
}
