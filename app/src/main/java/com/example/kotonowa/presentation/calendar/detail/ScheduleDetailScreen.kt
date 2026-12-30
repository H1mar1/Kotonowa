package com.example.kotonowa.presentation.calendar.detail

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.Lock
import androidx.core.graphics.toColorInt
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material.icons.outlined.Schedule
import com.example.kotonowa.presentation.common.openInGoogleMaps
import com.example.kotonowa.domain.model.Place
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import java.util.Locale
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.presentation.calendar.LinkTarget
import com.example.kotonowa.ui.theme.KotonowaTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 予定/タスクの詳細画面。
 *
 * ViewModel から状態を受け取り、操作（削除・戻る）を伝えるだけの役割。
 * 見た目は [ScheduleDetailContent] が描く（ViewModel を持たないので Preview で確認できる）。
 *
 * @param onNavigateBack 「戻る」を押したときに鳴らす呼び鈴
 * @param onDeleted 削除が終わったときに鳴らす呼び鈴。一覧へ戻るのに使う
 * @param onPasteToRoom ［トークに貼る］で貼る先が選ばれたら、そのトークと予定の id を添えて鳴らす呼び鈴（Step 53-G。行き先は NavHost が決める）
 */
@Composable
fun ScheduleDetailScreen(
    onNavigateBack: () -> Unit,
    onDeleted: () -> Unit,
    onEditClick:(String) -> Unit,
    onPasteToRoom: (ChatRoomId, String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScheduleDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // 削除できたら一覧へ戻る。ScheduleEditScreen の isSaved → onSaved() と同じ形。
    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    ScheduleDetailContent(
        uiState = uiState,
        onDeleteClick = viewModel::delete,
        onNavigateBack = onNavigateBack,
        onEditClick = onEditClick,
        // Step 53-G（Claude が書いた）
        onPasteClick = viewModel::openPasteDialog,
        // Step 55-C（Claude が書いた）
        onCopyClick = viewModel::openCopyDialog,
        onCopyReminderChange = viewModel::onCopyReminderChange,
        onCopyTargetClick = viewModel::addCopy,
        onDismissCopy = viewModel::closeCopyDialog,
        onDismissPaste = viewModel::closePasteDialog,
        onToggleCompleted = viewModel::toggleCompleted,   // Step 72（Claude）
        onMyReminderChange = viewModel::onMyReminderChange,   // Step 83（Claude）
        // 貼る先が選ばれたら、小窓を閉じてから、そのトークとこの予定の id を添えて呼び鈴を鳴らす（閉じずに行くと、戻ったとき開いたまま。33-H と同じ）
        onPasteTargetClick = { roomId ->
            viewModel.closePasteDialog()
            val item = uiState.item
            if (item != null) onPasteToRoom(roomId, item.id)
        },
        // TODO(63-A-2) LoginScreen の 63-A-2 と同じ 1 語
        modifier = modifier.systemBarsPadding(),
    )
}

/**
 * 詳細画面の見た目。ViewModel を受け取らず、必要なものを引数でもらうだけ。
 * こうしておくと [ScheduleDetailContentEventPreview] などで見た目だけ確認できる。
 */
@Composable
private fun ScheduleDetailContent(
    uiState: ScheduleDetailUiState,
    onDeleteClick: () -> Unit,
    onEditClick: (String) -> Unit,
    onNavigateBack: () -> Unit,
    onPasteClick: () -> Unit,
    onDismissPaste: () -> Unit,
    onPasteTargetClick: (ChatRoomId) -> Unit,
    onCopyClick: () -> Unit,
    onCopyReminderChange: (Int?) -> Unit,
    onCopyTargetClick: (String) -> Unit,
    onDismissCopy: () -> Unit,
    onToggleCompleted: () -> Unit = {},   // Step 72：タスクの完了チェック（Claude）
    onMyReminderChange: (Int?) -> Unit = {},   // Step 83：通知の行で選んだ分数を頭脳へ（Claude）
    modifier: Modifier = Modifier,
) {
    val item = uiState.item

    // Step 55-C：［ほかのカレンダーにも追加］の小窓（Claude が書いた）
    if (uiState.isCopyDialogOpen) {
        CopyTargetDialog(
            isLoading = uiState.isCopyLoading,
            targets = uiState.copyTargets,
            reminder = uiState.copyReminder,
            message = uiState.copyMessage,
            onReminderChange = onCopyReminderChange,
            onTargetClick = onCopyTargetClick,
            onDismiss = onDismissCopy,
        )
    }

    // Step 53-G：「どのトークに貼りますか？」の小窓（Claude が書いた）。開く・閉じるは頭脳の箱を見るだけ（消す確認と同じ）
    if (uiState.isPasteDialogOpen) {
        PasteTargetDialog(
            isLoading = uiState.isPasteLoading,
            targets = uiState.pasteTargets,
            onTargetClick = onPasteTargetClick,
            onDismiss = onDismissPaste,
        )
    }

    // Step 72：［削除］を押したら、すぐ消さずに確認する（Claude）。開いているかは画面の中だけの小さな状態（頭脳に持たせるほどではない）
    var isDeleteConfirmOpen by rememberSaveable { mutableStateOf(false) }
    if (isDeleteConfirmOpen && item != null) {
        val isCopy = item.linkedFrom != null
        AlertDialog(
            onDismissRequest = { isDeleteConfirmOpen = false },
            title = { Text(if (isCopy) "このカレンダーから外しますか？" else "削除しますか？") },
            text = {
                Text(
                    if (isCopy) "元の予定とほかのカレンダーの写しは残ります"
                    else "ほかのカレンダーにも入れていれば、そちらからも消えます"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    isDeleteConfirmOpen = false
                    onDeleteClick()
                }) {
                    Text(if (isCopy) "外す" else "削除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { isDeleteConfirmOpen = false }) { Text("やめる") } },
        )
    }

    // Step 72：上に「＜」だけの細いバー、真ん中に中身（スクロール）、下に横並びのボタン（Claude）
    Column(modifier = modifier.fillMaxSize()) {
        IconButton(onClick = onNavigateBack, enabled = !uiState.isDeleting) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
        }

        // 上から順に試し、最初に当てはまった 1 つだけが描かれる（§5-(64)）。
        // 「まだ読み込み中」→「読めなかった」→「読めた」の順。
        when {
            uiState.isLoading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator()
                }
            }

            item == null -> {
                Text(
                    text = uiState.errorMessage ?: "見つかりませんでした",
                    modifier = Modifier.padding(16.dp),
                )
            }

            else -> {
                DetailBody(
                    myReminder = uiState.myReminder,
                    onMyReminderChange = onMyReminderChange,
                    item = item,
                    calendarName = uiState.calendarName,
                    calendarColor = uiState.calendarColor,
                    canToggleCompleted = uiState.canEdit && item.linkedFrom == null && !uiState.isDeleting,
                    onToggleCompleted = onToggleCompleted,
                    errorMessage = uiState.errorMessage,
                    modifier = Modifier.weight(1f),
                )

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    val enabled = !uiState.isDeleting
                    // ［編集］：書き換えてよい人で、写しではないか元を作った人（Step 38-D・55-E と同じ条件）
                    if (uiState.canEdit && (item.linkedFrom == null || uiState.isOriginalCreator)) {
                        ActionButton(Icons.Outlined.Edit, "編集", enabled) { onEditClick(item.id) }
                    }
                    // ［追加］［貼る］：読める人なら誰にでも（Step 55-C・53-G）。ただし非公開の予定は出さない（Step 82。貼ったり写したりすると、ほかの人に中身が見えるため）
                    // TODO(82-D-2) 出す条件：この予定（item）が非公開ではない。誰の：〔箱〕item の ／ 何か：isPrivate が「いいえ」（先頭に !）
                    //   お手本：82-C-6 の !uiState.isPrivate（ここは状態ではなく予定そのものの isPrivate）
                    if (!item.isPrivate) {
                        ActionButton(Icons.Outlined.CalendarMonth, "追加", enabled, onClick = onCopyClick)
                        ActionButton(Icons.Outlined.ChatBubbleOutline, "貼る", enabled, onClick = onPasteClick)
                    }
                    // ［削除］：書き換えてよい人だけ。写しなら「外す」（Step 55-C）
                    if (uiState.canEdit) {
                        ActionButton(
                            Icons.Outlined.Delete,
                            if (item.linkedFrom != null) "外す" else "削除",
                            enabled,
                            color = MaterialTheme.colorScheme.error,
                        ) { isDeleteConfirmOpen = true }
                    }
                }
            }
        }
    }
}

/**
 * Step 72：詳細画面の中身（Claude）。題名・カレンダー・日時・リマインダー・メモを、絵つきの行で縦に並べる。
 */
@Composable
private fun DetailBody(
    item: ScheduleItem,
    calendarName: String?,
    calendarColor: String?,
    canToggleCompleted: Boolean,
    onToggleCompleted: () -> Unit,
    errorMessage: String?,
    myReminder: Int?,   // Step 83：自分のリマインダー（何分前）
    onMyReminderChange: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // --- 題名（予定は左に印、タスクは左に完了のチェック） ---
        Row(verticalAlignment = Alignment.CenterVertically) {
            when (item) {
                is ScheduleItem.Event -> Text(
                    item.mark ?: "●",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 12.dp),
                )
                is ScheduleItem.Task -> Checkbox(
                    checked = item.isCompleted,
                    onCheckedChange = { onToggleCompleted() },
                    enabled = canToggleCompleted,
                )
            }
            Text(
                item.title,
                style = MaterialTheme.typography.headlineSmall,
                // 完了したタスクは一覧と同じく打ち消し線（Step 16-D-3-d）
                textDecoration = if (item is ScheduleItem.Task && item.isCompleted) TextDecoration.LineThrough else null,
            )
        }

        // --- どのカレンダーか（色の丸＋名前） ---
        if (calendarName != null) {
            val dotColor = calendarColor?.let { hex -> Color(hex.toColorInt()) } ?: MaterialTheme.colorScheme.primary
            DetailRow(
                leading = {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(dotColor, CircleShape),
                    )
                },
                text = calendarName,
            )
        }

        // --- いつ ---
        DetailRow(icon = Icons.Outlined.Schedule, text = item.whenText())

        // --- 場所（予定だけ。Step 81-E） ---
        // TODO(81-E-1) この予定の場所。予定（Event）なら その place、タスクなら null
        //   item の〔型〕は親の ScheduleItem で、place は子の Event にしか無い。「Event として読めれば」の as?（§4-(141)）で包み、その「あれば、その」?.place
        //   形：(〔箱〕 as? 〔型〕)?.項目。〔型〕は ScheduleItem.Event
        val place = (item as? ScheduleItem.Event)?.place
        // TODO(81-E-2) 場所があるときだけ、行と地図を出す。誰の：上の〔箱〕place が ／ 何か：null でない
        //   お手本：すぐ下のメモの if (description != null)
        if (place != null) {
            // Google マップを開くには「アプリの窓口」（Context）が要る。画面からは LocalContext.current でもらう（grammar §8-(187) の②）
            val context = LocalContext.current
            DetailRow(
                icon = Icons.Outlined.Place,
                text = place.name,
                // TODO(81-E-3) 行が押されたら：〔箱〕context に〔係〕openInGoogleMaps(place) を頼む。押されたときにやるので { } で包む
                //   お手本：Step 21 の onCheckedChange = { onToggleCompleted(item) }（§1-(78) の②）
                onClick = {context.openInGoogleMaps(place)},
            )
            // TODO(81-E-4) 点（緯度・経度）があるときだけ小さな地図。誰の：〔箱〕place の ／ 何か：点がそろっているか（Place に Claude が書いた〔箱〕hasPoint）
            if (place.hasPoint) {
                PlaceMiniMap(
                    place = place,
                    onClick = { context.openInGoogleMaps(place) },   // 地図を押しても行と同じ（Claude）
                    modifier = Modifier.padding(start = 40.dp),         // 行の文字の書き始めにそろえる（絵 24dp ＋ すき間 16dp）
                )
            }
        }

        // --- リマインダー（Step 83：自分の分。押すと分数を選べる。行の形とメニューは Claude） ---
        // メニューを開いているかは画面の中だけの話なので、頭脳ではなく画面が覚える（消す確認の isDeleteConfirmOpen と同じ。Step 72）
        var isReminderMenuOpen by rememberSaveable { mutableStateOf(false) }
        Box {   // メニューは行の上に浮くので、行と同じ Box に入れる（§3-(96) ①。作成画面のリマインダーと同じ）
            DetailRow(
                icon = Icons.Outlined.Notifications,
                text = myReminder?.let { "${it}分前に通知（自分）" } ?: "通知なし（自分）",
                onClick = { isReminderMenuOpen = true },
                actionLabel = "自分のリマインダーを変える",
            )
            DropdownMenu(
                expanded = isReminderMenuOpen,
                onDismissRequest = { isReminderMenuOpen = false },
            ) {
                listOf<Int?>(null, 5, 10, 30).forEach { minutes ->
                    DropdownMenuItem(
                        text = { Text(minutes?.let { "${it}分前" } ?: "なし") },
                        onClick = {
                            isReminderMenuOpen = false
                            // TODO(83-E-4) 選んだ分数 minutes を、呼び鈴〔呼び鈴〕onMyReminderChange で頭脳へ渡す（鳴らすので () を付ける）
                            //   お手本：作成画面の onClick = { onReminderChange(minutes) } の中身
                            onMyReminderChange(minutes)
                        },
                    )
                }
            }
        }

        // --- メモ ---
        val description = item.description
        if (description != null) {
            DetailRow(icon = Icons.Outlined.Description, text = description)
        }

        // --- 非公開なら、そのことを出す（Step 82） ---
        // TODO(82-D-1) 出す条件：この予定（item）が非公開か。誰の：〔箱〕item の ／ 何か：isPrivate
        //   お手本：すぐ下の if (item.linkedFrom != null)。isPrivate はもう「はい／いいえ」なので != は要らない
        if (item.isPrivate) {
            DetailRow(icon = Icons.Outlined.Lock, text = "非公開（自分だけに見えます）")   // 行は Claude
        }

        // --- 写しなら、つながっていることを出す（Step 55-C） ---
        if (item.linkedFrom != null) {
            DetailRow(
                icon = Icons.Outlined.Link,
                text = "ほかのカレンダーの予定とつながっています（元が直されると、ここにも反映されます）",
            )
        }

        if (errorMessage != null) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error)
        }
    }
}

/** Step 72：絵＋文字の 1 行（Claude）。絵は Material Icons か、自分で描いたもの（カレンダーの色の丸）を渡す */
@Composable
private fun DetailRow(
    text: String,
    icon: ImageVector? = null,
    leading: @Composable () -> Unit = {},
    onClick: (() -> Unit)? = null,   // Step 81-E：押せる行（場所）。null なら押せない（今までの行）
    actionLabel: String = "Google マップで開く",   // Step 83：「›」の読み上げ。リマインダーの行で変える（Claude）
) {
    Row(
        verticalAlignment = Alignment.Top,
        // 押せる行だけ clickable を付ける。押せる行は文字の右に「›」を出し、文字をテーマの色にする（Claude）
        modifier = if (onClick != null) Modifier.fillMaxWidth().clickable(onClick = onClick) else Modifier,
    ) {
        // 絵の幅を 24dp にそろえ、文字の書き始めを全部の行でそろえる
        Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                leading()
            }
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 16.dp).weight(1f, fill = onClick != null),
        )
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = actionLabel,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Step 72：下に横並びにする、絵＋文字のボタン 1 つ（Claude） */
@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    color: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * Step 72：「いつ」の文字（Claude）。
 *  終日 … 12/16(水) 終日（何日かにまたがれば 12/16(水)〜12/18(金) 終日）
 *  同じ日 … 12/16(水) 15:00〜16:00
 *  またがる … 12/16(水) 15:00 〜 改行 12/23(水) 16:00
 *  タスク … 期限 12/16(水) 23:59
 */
private fun ScheduleItem.whenText(): String {
    val zone = ZoneId.systemDefault()
    return when (this) {
        is ScheduleItem.Task -> "期限 ${dueAt.atZone(zone).format(DISPLAY_FORMATTER)}"
        is ScheduleItem.Event -> {
            val start = startAt.atZone(zone)
            val end = endAt.atZone(zone)
            val sameDay = start.toLocalDate() == end.toLocalDate()
            when {
                allDay && sameDay -> "${start.format(DATE_ONLY_FORMATTER)} 終日"
                allDay -> "${start.format(DATE_ONLY_FORMATTER)}〜${end.format(DATE_ONLY_FORMATTER)} 終日"
                sameDay -> "${start.format(DISPLAY_FORMATTER)}〜${end.format(TIME_ONLY_FORMATTER)}"
                else -> "${start.format(DISPLAY_FORMATTER)} 〜\n${end.format(DISPLAY_FORMATTER)}"
            }
        }
    }
}

/**
 * ［ほかのカレンダーにも追加］の小窓（Step 55-C。Claude が書いた）。
 * 上でリマインダーを選び、下の入れ先を押すと、その場で写しができる（小窓は開いたまま。続けてほかにも入れられる）。
 */
@Composable
private fun CopyTargetDialog(
    isLoading: Boolean,
    targets: List<LinkTarget>,
    reminder: Int?,
    message: String?,
    onReminderChange: (Int?) -> Unit,
    onTargetClick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("どのカレンダーにも入れますか？") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // リマインダー（作成画面と同じ 4 つ。入れる写しにだけ付く）
                Text("入れた予定のリマインダー（何分前）", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf<Int?>(null, 5, 10, 30).forEach { minutes ->
                        FilterChip(
                            selected = reminder == minutes,
                            onClick = { onReminderChange(minutes) },
                            // 4 つが 1 行に収まるよう「前」は見出しに回した（53-H 前の確認で「30分前」が 2 行に折れた）
                            label = { Text(minutes?.let { "${it}分" } ?: "なし") },
                        )
                    }
                }
                when {
                    isLoading -> CircularProgressIndicator()
                    targets.isEmpty() -> Text("入れられるカレンダーがありません")
                    else -> LazyColumn {
                        items(targets, key = { target -> target.calendarId }) { target ->
                            TextButton(
                                // TODO(55-C-6) 押されたら：誰の：呼び鈴 onTargetClick を ／ 何をする：この行のカレンダーの id（target.calendarId）を添えて鳴らす
                                //   53-G-8 の onClick = { onTargetClick(target.roomId) } と同じ形（添えるものだけ違う）
                                onClick = { onTargetClick(target.calendarId) },
                                // もう入っているカレンダーは押せない
                                enabled = !target.alreadyLinked,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    if (target.alreadyLinked) "✓ ${target.name}（入っています）" else "📅 ${target.name}",
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                if (message != null) {
                    Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("閉じる") } },
    )
}

/**
 * 「どのトークに貼りますか？」（Step 53-G。Claude が書いた）。トーク一覧と同じ並び（新しい順）。
 * 貼ってもルールに断られないトークだけが来る（頭脳の openPasteDialog が絞る）。
 */
@Composable
private fun PasteTargetDialog(
    isLoading: Boolean,
    targets: List<PasteTarget>,
    onTargetClick: (ChatRoomId) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("どのトークに貼りますか？") },
        text = {
            when {
                isLoading -> CircularProgressIndicator()
                targets.isEmpty() -> Text("貼れるトークがありません")
                else -> LazyColumn {
                    items(targets, key = { target -> target.roomId.toString() }) { target ->
                        TextButton(
                            // TODO(53-G-8) 押されたら：誰の：呼び鈴 onTargetClick を ／ 何をする：この行のトーク（target.roomId）を添えて鳴らす
                            //   53-F-9 の onClick = { onPick(candidate.attachment) } と同じ形
                            onClick = { onTargetClick(target.roomId) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            // グループは 👥、DM は 👤（トーク一覧の丸と同じ見分け）
                            val mark = when (target.roomId) {
                                is ChatRoomId.Group -> "👥"
                                is ChatRoomId.Direct -> "👤"
                            }
                            Text("$mark ${target.title}", modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("やめる") } },
    )
}

// --- 日時を「読める文字」にする型紙 ---
// TODO(64-A) 曜日を日本語で（CalendarScreen の 64-A と同じ）
private val DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M/d(E) HH:mm", Locale.JAPAN)
private val DATE_ONLY_FORMATTER = DateTimeFormatter.ofPattern("M/d(E)", Locale.JAPAN)   // Step 72
private val TIME_ONLY_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")                  // Step 72

// --- Preview 専用のサンプルデータ（案B：この画面の中に持つ） ---
private val PREVIEW_EVENT = ScheduleItem.Event(
    id = "1",
    calendarId = "1",
    title = "打ち合わせ",
    description = "会議室A",
    createdBy = "1",
    startAt = Instant.parse("2026-08-14T05:00:00Z"),
    updatedAt = Instant.parse("2026-08-14T05:00:00Z"),
    endAt = Instant.parse("2026-08-14T06:00:00Z"),
    allDay = false,
    mark = "🏥",
    place = Place(name = "渋谷駅", latitude = null, longitude = null),   // Step 81-E：Preview では地図が描けないので点なし（行だけ）
)

private val PREVIEW_TASK = ScheduleItem.Task(
    id = "2",
    calendarId = "2",
    title = "レポート提出",
    description = null,
    createdBy = "2",
    dueAt = Instant.parse("2026-08-16T14:59:00Z"),
    updatedAt = Instant.parse("2026-08-14T05:00:00Z"),
    isCompleted = false,
)

// Step 38：予定の Preview は「編集できる人」、タスクの Preview は「閲覧者」（canEdit は既定で false）の見た目
@Preview(showBackground = true, name = "予定・編集できる人")
@Composable
private fun ScheduleDetailContentEventPreview() {
    KotonowaTheme {
        ScheduleDetailContent(
            uiState = ScheduleDetailUiState(item = PREVIEW_EVENT, isLoading = false, canEdit = true),
            onDeleteClick = {},
            onNavigateBack = {},
            onEditClick = {},
            onPasteClick = {},
            onDismissPaste = {},
            onPasteTargetClick = {},
            onCopyClick = {},
            onCopyReminderChange = {},
            onCopyTargetClick = {},
            onDismissCopy = {},
        )
    }
}

@Preview(showBackground = true, name = "タスク・閲覧者（編集・削除なし）")
@Composable
private fun ScheduleDetailContentTaskPreview() {
    KotonowaTheme {
        ScheduleDetailContent(
            uiState = ScheduleDetailUiState(item = PREVIEW_TASK, isLoading = false),
            onDeleteClick = {},
            onNavigateBack = {},
            onEditClick = {},
            onPasteClick = {},
            onDismissPaste = {},
            onPasteTargetClick = {},
            onCopyClick = {},
            onCopyReminderChange = {},
            onCopyTargetClick = {},
            onDismissCopy = {},
        )
    }
}

@Preview(showBackground = true, name = "トークに貼る（貼る先を選ぶ）")
@Composable
private fun ScheduleDetailPastePreview() {
    KotonowaTheme {
        ScheduleDetailContent(
            uiState = ScheduleDetailUiState(
                item = PREVIEW_EVENT,
                isLoading = false,
                isPasteDialogOpen = true,
                pasteTargets = listOf(
                    PasteTarget(ChatRoomId.Group("c1"), "school", null),
                    PasteTarget(ChatRoomId.Direct("u1_u2"), "tester@example.com", null),
                ),
            ),
            onDeleteClick = {},
            onNavigateBack = {},
            onEditClick = {},
            onPasteClick = {},
            onDismissPaste = {},
            onPasteTargetClick = {},
            onCopyClick = {},
            onCopyReminderChange = {},
            onCopyTargetClick = {},
            onDismissCopy = {},
        )
    }
}
