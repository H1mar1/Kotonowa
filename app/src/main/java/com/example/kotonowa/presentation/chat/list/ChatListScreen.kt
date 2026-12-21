package com.example.kotonowa.presentation.chat.list

import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import com.example.kotonowa.presentation.common.SettingsDivider
import com.example.kotonowa.presentation.common.AvatarIcon
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.ui.theme.KotonowaTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * トーク一覧（Step 49-E）。ViewModel 係。見た目は [ChatListContent]。
 *
 * 下のタブの 3 つ目「チャット」の行き先（49-F）。タブの画面なので「戻る」は置かない（タスク画面と同じ）。
 *
 * @param onRoomClick 行が押されたら、そのトークの札（グループか DM か）を添えて鳴らす呼び鈴（行き先は NavHost が札の種類で決める。51-H）
 * @param bottomBar 画面の下に置く部品（49-F で「カレンダー／タスク／チャット」のタブを渡す）
 */
@Composable
fun ChatListScreen(
    onRoomClick: (ChatRoomId) -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
    viewModel: ChatListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ChatListContent(
        uiState = uiState,
        // TODO(49-E-4) 誰の：この画面の呼び鈴を ／ 何をする：見た目係にそのまま手渡す
        //   型が同じ (String) -> Unit なので { } で包まない（§1-(78) の①。34-B-2 と同じ）
        onRoomClick = onRoomClick,
        bottomBar = bottomBar,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatListContent(
    uiState: ChatListUiState,
    onRoomClick: (ChatRoomId) -> Unit,
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text("チャット") }) },
        bottomBar = bottomBar,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // 条件だけの when（§5-(64)）。上から順に試して、最初に当たった枝だけ描く
            when {
                uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                uiState.errorMessage != null -> Text(
                    uiState.errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp),
                )

                // TODO(49-E-5) 空っぽの案内を出す条件：トークの行（uiState.rooms）が空か（49-D の「まだ発言はありません」の枝と同じ形）
                uiState.rows.isEmpty() -> Text(
                    "共有カレンダーに入るか、メンバー画面の［メッセージ］から話しかけると、ここにトークが出ます",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    // 行の見分けは札（roomId）。グループと DM で id が重なることは無いが、札ごと使うと種類も込みで見分けられる（§3-(66)）
                    items(uiState.rows, key = { row -> row.roomId.toString() }) { row ->
                        RoomRow(row = row, onClick = { onRoomClick(row.roomId) })
                        // Step 77：行と行の間の線は、名前の頭から引く（左の丸の下には引かない。設定画面の SettingsDivider と同じ考え方）
                        if (row != uiState.rows.last()) SettingsDivider(start = 80.dp)   // いちばん下の行の下には引かない
                    }
                }
            }
        }
    }
}

/**
 * トーク一覧の 1 行（Step 77 で区切り線のリストにした。Claude）。
 * 左に丸いアイコン、右は 2 段：上の段に名前と（右端に）最後の発言の時刻、下の段に最後の発言と（右端に）未読の赤い点。
 * 読んでいない発言があるトークは、名前を太字にして時刻をさくら色にする（LINE と同じ考え方）。
 */
@Composable
private fun RoomRow(
    row: ChatListRow,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Step 60：丸いアイコン（写真 → 絵文字 → 名前の頭文字。背景はグループ＝カレンダーの色／DM＝相手の色）
        AvatarIcon(
            photo = row.photoUrl,
            emoji = row.iconEmoji,
            color = row.color,
            name = row.title,
            size = 52.dp,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (row.hasUnread) FontWeight.Bold else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                val time = row.lastMessageAt?.toListTime()
                if (time != null) {
                    Text(
                        time,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.hasUnread) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.lastMessageText ?: "まだ発言はありません",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                // 未読の赤い点（Step 52-C。中身を書かない Badge() は小さな赤い点。grammar §3-(132)）
                if (row.hasUnread) {
                    Badge(modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** 時刻の型紙。今日の発言は「14:05」、それより前は「11/26」（Step 16 の DateTimeFormatter と同じ道具） */
private val LIST_TIME_FORMATTER = DateTimeFormatter.ofPattern("H:mm")
private val LIST_DATE_FORMATTER = DateTimeFormatter.ofPattern("M/d")

/**
 * 一覧の右端に出す時刻の文字（Instant の拡張関数。§4-㊱。CalendarScreen の toTimeText と同じ形）。
 * 今日の発言なら時刻、それより前なら月/日にする（LINE と同じ。昨日の 14:05 を「14:05」と出すと今日と見分けがつかない）。
 */
private fun Instant.toListTime(): String {
    val dateTime = atZone(ZoneId.systemDefault())   // 端末の時計（タイムゾーン）の日時にする（§4-(89)）
    // TODO(51-H-12) 「今日の発言か」の条件。誰の：この日時〔箱〕dateTime の ／ 何をする：日付だけにする〔係〕toLocalDate() → 今日の日付と同じか
    //   今日の日付は LocalDate.now()。比べ方は月の升目の isToday = date == today（Step 24 B-2）と同じ ==
    return if (dateTime.toLocalDate() == LocalDate.now()) dateTime.format(LIST_TIME_FORMATTER) else dateTime.format(
        LIST_DATE_FORMATTER
    )
}

// ---- Preview ----

private val PREVIEW_ROWS = listOf(
    ChatListRow(
        ChatRoomId.Direct("a_b"),
        "田中",
        null,
        "あとで送るね",
        Instant.parse("2026-11-30T05:05:00Z"),
        hasUnread = true,    // 読んでいない（赤い点が出る）
    ),
    ChatListRow(
        ChatRoomId.Group("1"),
        "school",
        "#4CAF50",
        "明日の時間割は？",
        Instant.parse("2026-11-29T10:00:00Z"),
        hasUnread = false,   // 読んだ
    ),
    ChatListRow(ChatRoomId.Group("2"), "家族", "#2196F3", null, null, hasUnread = false),   // まだ誰も話していない
)

@Preview(showBackground = true, name = "トークあり")
@Composable
private fun ChatListPreview() {
    KotonowaTheme {
        ChatListContent(
            uiState = ChatListUiState(rows = PREVIEW_ROWS, isLoading = false),
            onRoomClick = {},
        )
    }
}

@Preview(showBackground = true, name = "空っぽ")
@Composable
private fun ChatListEmptyPreview() {
    KotonowaTheme {
        ChatListContent(
            uiState = ChatListUiState(isLoading = false),
            onRoomClick = {},
        )
    }
}
