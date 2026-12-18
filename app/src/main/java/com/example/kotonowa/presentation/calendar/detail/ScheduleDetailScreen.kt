package com.example.kotonowa.presentation.calendar.detail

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

    // 上から順に試し、最初に当てはまった 1 つだけが描かれる（§5-(64)）。
    // 「まだ読み込み中」→「読めなかった」→「読めた」の順。
    when {
        uiState.isLoading -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = modifier.fillMaxSize(),   // 63-A：受け取った modifier から作る（Claude）。読み込み中の輪も画面の真ん中に
            ) {
                CircularProgressIndicator()
            }
        }

        item == null -> {
            Column(
                // 53-H：文字が画面の端にくっつかないよう、読めたとき（下の else）と同じ 16dp の余白を付けた
                modifier = modifier   // 63-A：外で足した余白（systemBarsPadding）を捨てないよう、受け取った modifier から作る（Claude）
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                Text(
                    text = uiState.errorMessage ?: "見つかりませんでした"
                )
                TextButton(onClick = onNavigateBack) {
                    Text("戻る")
                }

            }

        }

        else -> {
            val dateText = when (item) {
                is ScheduleItem.Event ->
                    if (item.allDay) "${item.startAt.toDisplayText()} 終日"
                    else "${item.startAt.toDisplayText()}〜${item.endAt.toDisplayText()}"

                is ScheduleItem.Task -> {
                    val base = "期限 ${item.dueAt.toDisplayText()}"
                    if (item.isCompleted) "$base(完了)" else base
                }
            }
            val description = item.description
            val message = uiState.errorMessage

            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = modifier   // 63-A：外で足した余白（systemBarsPadding）を捨てないよう、受け取った modifier から作る（Claude）
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleLarge
                )

                Text(dateText)

                if (description != null) {
                    Text(description)
                }

                // Step 55-C：写しなら、つながっていることを出す（Claude が書いた）
                if (item.linkedFrom != null) {
                    Text(
                        "🔗 ほかのカレンダーの予定とつながっています（元が直されると、ここにも反映されます）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (message != null) {
                    Text(message, color = MaterialTheme.colorScheme.error)
                }

                // TODO(Step 19-E): 「編集」ボタンを追加する。onEditClick: () -> Unit を
                //   ScheduleDetailContent / ScheduleDetailScreen の引数に足し、
                //   KotonowaNavHost 側で navController.navigate(Routes.scheduleEditItem(id)) を渡す
                //   （onDeleteClick / onNavigateBack と同じ「呼び鈴」の形。行き先は NavHost だけが知る）。

                // Step 38-D：［編集］［削除］は書き換えてよい人にだけ出す。［戻る］は誰にでも出す
                // TODO(38-D-1) 出す条件。誰の：状態の ／ 何か：書き換えてよいか（ホームの「＋」の 38-B-2 と同じ形）
                if (uiState.canEdit) {
                    // Step 55-C：［編集］は、書き換えてよい人の中でも「写しではない」ときだけ出していた
                    // TODO(55-E-9) 写しでも、元を作った人（uiState.isOriginalCreator）なら出す
                    //   条件：「写しではない（55-C-7 で書いた式）」または「元を作った人」。「または」は ||
                    if (item.linkedFrom==null || uiState.isOriginalCreator) {
                        Button(onClick = {onEditClick(item.id)},
                            enabled =  !uiState.isDeleting,) {
                            Text("編集")
                        }
                    }
                    Button(
                        onClick = onDeleteClick,
                        enabled = !uiState.isDeleting
                    ) {
                        // Step 55-C：写しの［削除］は「このカレンダーから外す」（元・ほかの写しは残る。Claude が書いた）
                        Text(if (item.linkedFrom != null) "このカレンダーから外す" else "削除")
                    }
                    // 元の［削除］には一言添える（写しがあるかはここでは分からないので、いつも出す。Claude が書いた）
                    if (item.linkedFrom == null) {
                        Text(
                            "ほかのカレンダーにも入れていれば、そちらからも消えます",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Step 55-C：［ほかのカレンダーにも追加］も読める人なら誰にでも出す（入れ先は自分が書き込めるカレンダーだけ。Claude が書いた）
                OutlinedButton(onClick = onCopyClick, enabled = !uiState.isDeleting) {
                    Text("ほかのカレンダーにも追加")
                }

                // Step 53-G：［トークに貼る］は読める人なら誰にでも出す（閲覧者もトークでは話せる。要件定義書 §3.6）
                OutlinedButton(onClick = onPasteClick, enabled = !uiState.isDeleting) {
                    Text("トークに貼る")
                }

                TextButton(onClick = onNavigateBack, enabled = !uiState.isDeleting) {
                    Text("戻る")
                }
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

private fun Instant.toDisplayText(): String =
    atZone(ZoneId.systemDefault()).format(DISPLAY_FORMATTER)

// --- Preview 専用のサンプルデータ（案B：この画面の中に持つ） ---
private val PREVIEW_EVENT = ScheduleItem.Event(
    id = "1",
    calendarId = "1",
    title = "打ち合わせ",
    description = "会議室A",
    createdBy = "1",
    reminderMinutesBefore = null,
    startAt = Instant.parse("2026-08-14T05:00:00Z"),
    updatedAt = Instant.parse("2026-08-14T05:00:00Z"),
    endAt = Instant.parse("2026-08-14T06:00:00Z"),
    allDay = false,
)

private val PREVIEW_TASK = ScheduleItem.Task(
    id = "2",
    calendarId = "2",
    title = "レポート提出",
    description = null,
    createdBy = "2",
    reminderMinutesBefore = null,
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
