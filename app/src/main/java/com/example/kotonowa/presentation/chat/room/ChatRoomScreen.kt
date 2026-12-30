package com.example.kotonowa.presentation.chat.room

import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import com.example.kotonowa.presentation.common.openInGoogleMaps
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import java.util.Locale
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.itemsIndexed
import com.example.kotonowa.presentation.common.BackIconButton
import com.example.kotonowa.presentation.common.AvatarIcon
import com.example.kotonowa.domain.model.ChatProfile
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import java.time.LocalDate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.domain.model.ChatAttachment
import com.example.kotonowa.domain.model.ChatMessage
import com.example.kotonowa.ui.theme.KotonowaTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 吹き出しの横の時刻（「15:04」） */
private val TIME_FORMATTER = DateTimeFormatter.ofPattern("H:mm")

/** 貼った予定のカードの日時（Step 53-D）。一覧の行（CalendarScreen）と同じ書式：「8/14(金) 14:00」「8/14(金) 終日」 */
// TODO(64-A) 曜日を日本語で（CalendarScreen の 64-A と同じ）
private val CARD_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("M/d(E) H:mm", Locale.JAPAN)
// TODO(64-A) 曜日を日本語で（CalendarScreen の 64-A と同じ）
private val CARD_DATE_FORMATTER = DateTimeFormatter.ofPattern("M/d(E)", Locale.JAPAN)

/**
 * トーク画面（Step 49-D）。ViewModel 係。見た目は [ChatRoomContent]。
 *
 * @param onNavigateBack 上のバーの「＜」が押されたら鳴らす呼び鈴（行き先は NavHost が決める）
 * @param onAttachmentClick 吹き出しの予定のカードが押されたら、その予定の id を添えて鳴らす呼び鈴（Step 53-D。行き先は NavHost が決める）
 */
@Composable
fun ChatRoomScreen(
    onNavigateBack: () -> Unit,
    onAttachmentClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChatRoomViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ChatRoomContent(
        uiState = uiState,
        onInputChange = viewModel::onInputChange,
        onSend = viewModel::send,
        // TODO(53-E-6) 札の ✕：頭脳の clearAttachment を、見た目係にそのまま手渡す（すぐ上の onSend と同じ形。§1-(78) の①）
        onClearAttachment = viewModel::clearAttachment,
        // Step 53-F：📎 の一覧（開く・閉じるは Claude が繋いだ）
        onOpenPicker = viewModel::openPicker,
        onClosePicker = viewModel::closePicker,
        // TODO(53-F-8) 一覧で選ばれたら：頭脳の pickAttachment を、見た目係にそのまま手渡す（すぐ上の 2 行と同じ形）
        onPickAttachment = viewModel::pickAttachment,
        // TODO(50-D-1) 頭脳の 3 つの仕事を、見た目係にそのまま手渡す（すぐ上の 2 行と同じ形。§1-(78) の①）
        //   長押し … onMessageLongPress ／ ［やめる］… dismissDelete ／ ［消す］… confirmDelete
        onMessageLongPress = viewModel::onMessageLongPress,
        onDismissDelete = viewModel::dismissDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onNavigateBack = onNavigateBack,
        onAttachmentClick = onAttachmentClick,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatRoomContent(
    uiState: ChatRoomUiState,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onClearAttachment: () -> Unit,
    onOpenPicker: () -> Unit,
    onClosePicker: () -> Unit,
    onPickAttachment: (ChatAttachment) -> Unit,
    onMessageLongPress: (ChatMessage) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onNavigateBack: () -> Unit,
    onAttachmentClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 「この発言を消しますか？」（Step 50。grammar §3-(149)）。
    // 確認中の発言（deleteTarget）があるときだけ出す。開く・閉じるは画面が持たず、頭脳の箱を見るだけ（Step 17 のピッカーと同じ）
    // TODO(50-D-3) 出す条件：状態の deleteTarget が null でないか（詳細画面の「errorMessage != null」と同じ形）
    if (uiState.deleteTarget != null) {
        AlertDialog(
            // ダイアログの外や端末の「戻る」が押されたとき。［やめる］と同じ扱い
            onDismissRequest = onDismissDelete,
            title = { Text("この発言を消しますか？") },
            text = { Text("消した発言は元に戻せません。ほかのメンバーの画面からも消えます") },
            confirmButton = {
                // TODO(50-D-4) 押されたら：呼び鈴 onConfirmDelete を（渡すだけなので () は付けない）。消している途中は押せない
                TextButton(
                    onClick = onConfirmDelete,
                    enabled = !uiState.isDeleting
                ) { Text("消す") }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) { Text("やめる") }
            },
        )
    }

    // 📎 の「貼る予定を選ぶ」一覧（Step 53-F。Claude が書いた）。開く・閉じるは頭脳の箱を見るだけ（消す確認と同じ）
    if (uiState.isPickerOpen) {
        AttachmentPickerSheet(
            isLoading = uiState.isPickerLoading,
            candidates = uiState.pickerCandidates,
            onPick = onPickAttachment,
            onDismiss = onClosePicker,
        )
    }

    // 一覧のスクロール位置を覚えておく係（grammar §3-(148)。Claude が書いた）
    val listState = rememberLazyListState()

    // 発言が増えたら、いちばん下（最新）までスクロールする。
    // 鍵（messages.size）が変わったときだけ中身が動く（grammar §3-(148)。Claude が書いた）
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(uiState.title) },
                navigationIcon = { BackIconButton(onClick = onNavigateBack) },
            )
        },
        // 入力欄は画面の下に固定。キーボードが出たら、その上に押し上げる（imePadding。grammar §3-(148)）
        bottomBar = {
            InputBar(
                input = uiState.input,
                attachment = uiState.pendingAttachment,
                isSending = uiState.isSending,
                errorMessage = uiState.errorMessage,
                onInputChange = onInputChange,
                onSend = onSend,
                onClearAttachment = onClearAttachment,
                onOpenPicker = onOpenPicker,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                uiState.messages.isEmpty() -> Text(
                    "まだ発言はありません。最初のひとことを送ってみましょう",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                )

                else -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Step 60：itemsIndexed は「何番目か（index）」も一緒にくれる版（grammar §3-(174)）。1 つ前の発言と比べるために使う
                    itemsIndexed(
                        uiState.messages,
                        key = { _, message -> message.id }) { index, message ->
                        // TODO(49-D-7) 自分の発言か：この発言の送った人の uid が、状態の myUid と同じか（==）
                        val isMine = message.senderUid == uiState.myUid
                        // TODO(50-D-2) 長押しされたら：誰の：呼び鈴 onMessageLongPress を ／ 何をする：この発言（message）を添えて鳴らす
                        //   値を添えるので { } で包む（§1-(78) の②。49-E-6 の onClick = { onRoomClick(calendar.id) } と同じ形）
                        // Step 60：同じ人が続けて送ったときは、2 つ目からアイコンと名前を省く（LINE と同じ）
                        // TODO(60-C-2) 先頭（index が 0）か、1 つ前の発言（uiState.messages[index - 1]）の送った人の uid が、この発言と違うなら true
                        //   「または」は ||（§5-㉒）。先頭を先に調べると、index - 1 が -1 になるときは右側を見ない（§4-(122) の ||）
                        val showHeader =
                            index == 0 || uiState.messages[index - 1].senderUid != message.senderUid
                        // Step 68-A：日が変わったところに「12月19日(土)」の区切り（部品 DateDivider と日付の求め方 dateOf は Claude）
                        // TODO(68-A-1) 先頭（index が 0）か、1 つ前の発言の日付（dateOf(uiState.messages[index - 1])）が、この発言の日付（dateOf(message)）と違うなら true
                        //   お手本：すぐ上の showHeader（比べるものが「送った人の uid」から「日付」に変わるだけ）
                        val showDate = index == 0 || dateOf(uiState.messages[index - 1]) != dateOf(message)
                        if (showDate) DateDivider(dateOf(message))
                        // 日付の区切りの直後は、同じ人の続きでもアイコンと名前を出し直す（区切りの下から読み始めても誰の発言か分かるように）
                        val showHeaderAfterDate = showHeader || showDate
                        MessageBubble(
                            message = message,
                            isMine = isMine,
                            // その人の今の名前とアイコン（無ければ null。画面は発言に写した名前で出す）
                            profile = uiState.profiles[message.senderUid],
                            showHeader = showHeaderAfterDate,
                            onLongPress = { onMessageLongPress(message) },
                            onAttachmentClick = onAttachmentClick,   // Step 53-D：型が同じ (String) -> Unit なのでそのまま手渡す（§1-(78) の①）
                        )
                    }
                }
            }
        }
    }
}

/**
 * 発言 1 つ。自分の発言は右・色付き、他の人の発言は左・灰色で、上に名前を出す（LINE と同じ並べ方）。
 *
 * @param onLongPress 吹き出しが長押しされたら鳴らす呼び鈴（Step 50）。自分の発言にだけ付ける
 * @param onAttachmentClick 貼った予定のカードが押されたら、予定の id を添えて鳴らす呼び鈴（Step 53-D）
 */
@Composable
private fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    profile: ChatProfile?,   // Step 60：その人の今の名前とアイコン
    showHeader: Boolean,     // Step 60：アイコンと名前を出すか（同じ人が続けて送った 2 つ目からは false）
    onLongPress: () -> Unit,
    onAttachmentClick: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        // TODO(49-D-8) 横の寄せ方：自分の発言なら右（Arrangement.End）、そうでなければ左（Arrangement.Start）
        //   if は「答えを返す式」として使える（grammar §5-㊳。38-B の色の出し分けと同じ形：if (条件) A else B）
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        // Step 60：相手の発言の左に丸いアイコン（Claude が書いた）。続けて送った 2 つ目からは、同じ幅の空きだけ置いて吹き出しの位置を揃える
        if (!isMine) {
            if (showHeader) {
                AvatarIcon(
                    photo = profile?.photoUrl,
                    emoji = profile?.iconEmoji,
                    color = profile?.iconColor,
                    name = profile?.name ?: message.senderName,
                    size = 36.dp,
                )
            } else {
                Spacer(Modifier.width(36.dp))
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        ) {
            // 他の人の発言だけ、上に小さく名前（自分の発言に自分の名前は要らない）
            if (!isMine && showHeader) {
                Text(
                    // Step 60：今の名前（表に無ければ、発言に写した名前）
                    profile?.name ?: message.senderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Step 68-B：時刻を吹き出しの「横の下」に置く（Row の下揃え。Claude）。吹き出しの中身は BubbleBody、時刻は TimeText に分けた
            Row(verticalAlignment = Alignment.Bottom) {
                // TODO(68-B-1) 並べる順番。自分の発言は「時刻 → 吹き出し」（時刻が内側＝左）、相手の発言は「吹き出し → 時刻」（時刻が内側＝右）
                //   if (isMine) { 1 つ目; 2 つ目 } else { 1 つ目; 2 つ目 } の形。{ } の中は 1 行に 1 つずつ書く
                //   使う部品：TimeText(message, modifier = Modifier.padding(horizontal = 4.dp)) と BubbleBody(message, isMine, onLongPress, onAttachmentClick)
                if (isMine) {
                    TimeText(message, modifier = Modifier.padding(horizontal = 4.dp))
                    BubbleBody(message, isMine, onLongPress, onAttachmentClick)
                } else {
                    BubbleBody(message, isMine, onLongPress, onAttachmentClick)
                    TimeText(message, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
    }
}

/** Step 68-B：吹き出しの中身（Step 49〜53 の Surface をそのまま移した。Claude） */
@Composable
private fun BubbleBody(
    message: ChatMessage,
    isMine: Boolean,
    onLongPress: () -> Unit,
    onAttachmentClick: (String) -> Unit,
) {
    Surface(
        // TODO(68-D-1) 吹き出しの形：自分の発言なら MY_BUBBLE_SHAPE（右下だけ小さい角）、そうでなければ OTHER_BUBBLE_SHAPE（左上だけ小さい角）
        //   お手本：すぐ下の color（if (isMine) A else B）
        shape = if (isMine) MY_BUBBLE_SHAPE else OTHER_BUBBLE_SHAPE,
        color = if (isMine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (isMine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        // 吹き出しが画面いっぱいに広がらないよう、幅の上限を決める。
        // 自分の発言にだけ長押しを付ける（他の人の発言は押しても何も起きない。grammar §3-(149)。Claude が書いた）
        modifier = Modifier
            .widthIn(max = 280.dp)
            .then(
                if (isMine) Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = onLongPress
                )
                else Modifier
            ),
    ) {
        // Step 53-D：吹き出しの中を「予定のカード」と「一言」の縦 2 段にする（どちらも無いことがある）
        Column {
            // 予定を貼っていればカード（スマートキャストのため、一度 val に受けてから if。Step 18-D の description と同じ）
            val attachment = message.attachment
            if (attachment != null) {
                AttachmentCard(
                    attachment = attachment,
                    // TODO(53-D-1) 押されたら：誰の：呼び鈴 onAttachmentClick を ／ 何をする：この写しの予定の id（attachment.itemId）を添えて鳴らす
                    //   値を添えるので { } で包む（§1-(78) の②。すぐ上の onLongPress = { onMessageLongPress(message) } と同じ形）
                    onClick = { onAttachmentClick(attachment.itemId) },
                    // 53-H：カードの上でも長押しで「消しますか？」を出す（自分の発言だけ。Claude が足した）。
                    //   カードは自分で押されたことを受け取るので、吹き出しの長押しまで届かず、一言の無い発言を消せなかった
                    onLongPress = if (isMine) onLongPress else null,
                )
            }
            // 一言。予定だけ貼って一言を添えなかった発言は本文が空なので、空の行を出さない
            // TODO(53-D-2) 出す条件：この発言の本文（message.text）が「空白だけではない」か（49-D の［送信］の enabled の input.isNotBlank() と同じ係）
            if (message.text != "") {
                Text(
                    message.text,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

/** Step 68-B：吹き出しの横の小さな時刻「15:16」（Claude） */
@Composable
private fun TimeText(message: ChatMessage, modifier: Modifier = Modifier) {
    Text(
        message.createdAt.atZone(ZoneId.systemDefault()).format(TIME_FORMATTER),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

/**
 * Step 68-A：日付の区切り「── 12月19日(土) ──」（Claude）。
 * 真ん中に小さく日付、その左右に細い線（HorizontalDivider を weight(1f) で残りの幅いっぱいに）。
 */
@Composable
private fun DateDivider(date: LocalDate) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            date.format(DIVIDER_DATE_FORMATTER),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

/** Step 68-A：発言を送った日（端末の時計で。Claude） */
private fun dateOf(message: ChatMessage): LocalDate =
    message.createdAt.atZone(ZoneId.systemDefault()).toLocalDate()

/** Step 68-A：区切りの日付の型紙 */
private val DIVIDER_DATE_FORMATTER = DateTimeFormatter.ofPattern("M月d日(E)", Locale.JAPAN)

/**
 * Step 68-D：吹き出しの形（Claude）。角を 1 つだけ小さくして、しっぽのように「誰の側から出た吹き出しか」を見せる。
 * 名前付き引数で 4 つの角を指定（grammar §3-(183)）。自分＝右下、相手＝左上（アイコンのある側）
 */
private val MY_BUBBLE_SHAPE = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 4.dp, bottomStart = 16.dp)
private val OTHER_BUBBLE_SHAPE = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)

/**
 * 吹き出しの中の、貼った予定のカード（Step 53-D）。
 * 上に小さく「予定」「タスク」、その下に題名、日時。押すとその予定の詳細画面（行き先は NavHost）。
 * 中身は貼った時点の写し（ChatAttachment）なので、予定を読みに行かずに描ける。
 */
@Composable
private fun AttachmentCard(
    attachment: ChatAttachment,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?
) {
    // 押す（詳細へ）と長押し（消す確認）の両方を受け取るため、押せる版の Card ではなく combinedClickable を付ける（grammar §3-(149)。53-H で Claude が変えた）。
    // onLongPress が null（他の人の発言）なら長押しには何もしない
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .padding(4.dp)   // Step 68-D：吹き出しとの間を 8 → 4dp に詰め、二重の枠に見えにくくした（Claude）
            .clip(CardDefaults.shape)   // 押したときの波紋をカードの角丸の形に収める
            .combinedClickable(onClick = onClick, onLongClick = onLongPress),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            // TODO(53-D-3) ラベルの文字：この写しがタスクなら（attachment.isTask）"📋 タスク"、そうでなければ "📅 予定"
            //   if を「答えを返す式」として使う（§5-(68)。すぐ上の MessageBubble の if (isMine) A else B と同じ形）
            Text(
                if (attachment.isTask) "📝タスク" else "🗓️予定",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(attachment.title, style = MaterialTheme.typography.titleSmall)
            Text(
                attachment.toCardWhenText(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // Step 81-F：場所があれば 📍 の 1 行。この行だけは押すと Google マップ（カードのほかの所は今までどおり詳細画面）（Claude）
            val place = attachment.place
            if (place != null) {
                val context = LocalContext.current
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        // TODO(81-F-3) 押されたら：〔箱〕context に〔係〕openInGoogleMaps(place) を頼む（81-E-3 と同じ 1 行）
                        .clickable(onClick = {context.openInGoogleMaps(place)}),
                ) {
                    Icon(
                        Icons.Outlined.Place,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        place.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
    }
}

/**
 * カードの日時の文字（Step 53-D。Claude が書いた）。
 * タスクは「期限 8/16(日) 23:59」、終日の予定は「8/14(金) 終日」、それ以外の予定は「8/14(金) 14:00」。
 * 写しには開始の時刻しか無いので、予定の終わりの時刻は出さない（詳細画面で見られる）。
 */
private fun ChatAttachment.toCardWhenText(): String {
    val dateTime = at.atZone(ZoneId.systemDefault())   // 端末の時計の日時にする（§4-(89)）
    return when {
        isTask -> "期限 ${dateTime.format(CARD_DATE_TIME_FORMATTER)}"
        allDay -> "${dateTime.format(CARD_DATE_FORMATTER)} 終日"
        else -> dateTime.format(CARD_DATE_TIME_FORMATTER)
    }
}

/**
 * 画面の下の入力欄と［送信］ボタン。キーボードが出たらその上に乗る。
 */
@Composable
private fun InputBar(
    input: String,
    attachment: ChatAttachment?,
    isSending: Boolean,
    errorMessage: String?,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onClearAttachment: () -> Unit,
    onOpenPicker: () -> Unit,
) {
    Surface(tonalElevation = 3.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(8.dp),
        ) {
            // Step 53-E：次の発言に貼る予定の札（Claude が書いた）。貼っていなければ出さない
            if (attachment != null) {
                PendingAttachmentChip(attachment = attachment, onClear = onClearAttachment)
            }
            if (errorMessage != null) {
                Text(
                    errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Step 53-F：予定を貼る（Claude が書いた）。送っている途中は押せない
                IconButton(onClick = onOpenPicker, enabled = !isSending) {
                    Icon(Icons.Filled.AttachFile, contentDescription = "予定を貼る")
                }
                OutlinedTextField(
                    // TODO(49-D-9) 今の値と、変化の返し先（MemberListScreen の招待のメール欄と同じ形）
                    value = input,
                    onValueChange = onInputChange,
                    placeholder = { Text("メッセージ") },
                    // 長い文は 4 行まで広がり、それ以上は欄の中でスクロール
                    maxLines = 4,
                    // Step 68-C：角の丸い細長い入力欄
                    // TODO(68-C-1) 欄の形。角の丸み 24.dp の RoundedCornerShape（お手本：PendingAttachmentChip の shape = RoundedCornerShape(8.dp)）
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.weight(1f),
                )
                // Step 68-C：［送信］を丸い矢印のボタンに（FilledIconButton。形・色は Claude。grammar §3-(183)）
                FilledIconButton(
                    // TODO(49-D-10) 押されたら：呼び鈴 onSend を（渡すだけなので () は付けない。Step 35-E の ⚠️）
                    onClick = onSend,
                    // 送っている途中・空白だけのときは押せない
                    // TODO(53-E-7) 予定を貼っていれば、一言が空でも押せるようにする
                    //   押せるのは「送っている途中でない」かつ「一言が空白だけではない または 貼る予定がある（attachment != null）」とき
                    //   今の input.isNotBlank() の部分を ( ) で包んで、|| で「貼る予定がある」を足す（( ) が無いと && が先に計算されて意味が変わる。§4-(81)）
                    enabled = !isSending && (input.isNotBlank() || attachment != null),
                    modifier = Modifier.padding(start = 8.dp),
                ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "送信") }
            }
        }
    }
}

/**
 * 入力欄の上の「次の発言に貼る予定」の札（Step 53-E。Claude が書いた）。
 * 吹き出しのカード（[AttachmentCard]）と同じ写しを、1 行に縮めて出す。✕ で外す。
 */
@Composable
private fun PendingAttachmentChip(attachment: ChatAttachment, onClear: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${if (attachment.isTask) "📝" else "🗓️"} ${attachment.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(attachment.toCardWhenText(), style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onClear) { Icon(Icons.Filled.Close, contentDescription = "貼るのをやめる") }
        }
    }
}

/**
 * 📎 の「貼る予定を選ぶ」一覧（Step 53-F。Claude が書いた）。画面の下からせり上がる小窓（grammar §3-(159)）。
 *
 * @param onPick 1 つ選ばれたら、その写しを添えて鳴らす呼び鈴
 * @param onDismiss 小窓の外・下へのスワイプ・端末の「戻る」で閉じられたら鳴らす呼び鈴
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachmentPickerSheet(
    isLoading: Boolean,
    candidates: List<AttachCandidate>,
    onPick: (ChatAttachment) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("貼る予定を選ぶ", style = MaterialTheme.typography.titleMedium)
            Text(
                "今日から 60 日・近い順",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            when {
                isLoading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }

                candidates.isEmpty() -> Text(
                    "貼れる予定がありません",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )

                else -> LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(
                        candidates,
                        key = { candidate -> candidate.attachment.itemId }) { candidate ->
                        PickerRow(
                            candidate = candidate,
                            // TODO(53-F-9) 押されたら：誰の：呼び鈴 onPick を ／ 何をする：この行の写し（candidate.attachment）を添えて鳴らす
                            //   53-D-1 の onClick = { onAttachmentClick(attachment.itemId) } と同じ形（添えるものだけ違う）
                            onClick = { onPick(candidate.attachment) },
                        )
                    }
                }
            }
        }
    }
}

/** 📎 の一覧の 1 行（Claude が書いた）。吹き出しのカードと同じ並び＋どのカレンダーか */
@Composable
private fun PickerRow(candidate: AttachCandidate, onClick: () -> Unit) {
    val attachment = candidate.attachment
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                "${if (attachment.isTask) "📝 タスク" else "🗓️ 予定"} ・ ${candidate.calendarName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                attachment.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(attachment.toCardWhenText(), style = MaterialTheme.typography.bodySmall)
        }
    }
}

// ---- Preview：自分と他の人の発言が交互に ----

private val PREVIEW_MESSAGES = listOf(
    ChatMessage(
        "1",
        "other",
        "test@example.com",
        "明日の会議、場所はどこでしたっけ？",
        Instant.parse("2026-11-24T06:00:00Z")
    ),
    ChatMessage("2", "me", "tester", "3 階の会議室です！", Instant.parse("2026-11-24T06:01:00Z")),
    ChatMessage(
        "3",
        "other",
        "test@example.com",
        "ありがとうございます。資料はカレンダーの予定に貼っておきますね",
        Instant.parse("2026-11-24T06:02:00Z")
    ),
    // Step 53-D：予定を貼った発言（一言あり）と、タスクだけ貼った発言（一言なし）
    ChatMessage(
        "4",
        "other",
        "test@example.com",
        "この会議です",
        Instant.parse("2026-11-24T06:03:00Z"),
        attachment = ChatAttachment(
            "e1",
            "c1",
            "定例会議",
            false,
            Instant.parse("2026-11-25T05:00:00Z"),
            false
        ),
    ),
    ChatMessage(
        "5",
        "me",
        "tester",
        "",
        Instant.parse("2026-11-24T06:04:00Z"),
        attachment = ChatAttachment(
            "t1",
            "c1",
            "資料を印刷",
            true,
            Instant.parse("2026-11-25T14:59:00Z"),
            false
        ),
    ),
)

@Preview(showBackground = true)
@Composable
private fun ChatRoomPreview() {
    KotonowaTheme {
        ChatRoomContent(
            uiState = ChatRoomUiState(
                title = "school",
                messages = PREVIEW_MESSAGES,
                myUid = "me",
                input = "了解です",
                isLoading = false,
            ),
            onInputChange = {},
            onSend = {},
            onClearAttachment = {},
            onOpenPicker = {},
            onClosePicker = {},
            onPickAttachment = {},
            onMessageLongPress = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onNavigateBack = {},
            onAttachmentClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatRoomEmptyPreview() {
    KotonowaTheme {
        ChatRoomContent(
            uiState = ChatRoomUiState(title = "school", isLoading = false),
            onInputChange = {},
            onSend = {},
            onClearAttachment = {},
            onOpenPicker = {},
            onClosePicker = {},
            onPickAttachment = {},
            onMessageLongPress = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onNavigateBack = {},
            onAttachmentClick = {},
        )
    }
}

@Preview(showBackground = true, name = "消す確認")
@Composable
private fun ChatRoomDeletePreview() {
    KotonowaTheme {
        ChatRoomContent(
            uiState = ChatRoomUiState(
                title = "school",
                messages = PREVIEW_MESSAGES,
                myUid = "me",
                isLoading = false,
                deleteTarget = PREVIEW_MESSAGES[1],
            ),
            onInputChange = {},
            onSend = {},
            onClearAttachment = {},
            onOpenPicker = {},
            onClosePicker = {},
            onPickAttachment = {},
            onMessageLongPress = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onNavigateBack = {},
            onAttachmentClick = {},
        )
    }
}

@Preview(showBackground = true, name = "予定を貼って送る前")
@Composable
private fun ChatRoomAttachingPreview() {
    KotonowaTheme {
        ChatRoomContent(
            uiState = ChatRoomUiState(
                title = "school",
                messages = PREVIEW_MESSAGES,
                myUid = "me",
                isLoading = false,
                pendingAttachment = ChatAttachment(
                    "e1",
                    "c1",
                    "定例会議",
                    false,
                    Instant.parse("2026-11-25T05:00:00Z"),
                    false
                ),
            ),
            onInputChange = {},
            onSend = {},
            onClearAttachment = {},
            onOpenPicker = {},
            onClosePicker = {},
            onPickAttachment = {},
            onMessageLongPress = {},
            onDismissDelete = {},
            onConfirmDelete = {},
            onNavigateBack = {},
            onAttachmentClick = {},
        )
    }
}

@Preview(showBackground = true, name = "📎 の一覧（中身）")
@Composable
private fun AttachmentPickerRowsPreview() {
    // ModalBottomSheet は Preview で開かないので、中の行だけ並べて見る
    KotonowaTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PickerRow(
                AttachCandidate(
                    ChatAttachment(
                        "e1",
                        "c1",
                        "定例会議",
                        false,
                        Instant.parse("2026-11-25T05:00:00Z"),
                        false
                    ), "school"
                ),
                onClick = {},
            )
            PickerRow(
                AttachCandidate(
                    ChatAttachment(
                        "t1",
                        "me",
                        "資料を印刷",
                        true,
                        Instant.parse("2026-11-25T14:59:00Z"),
                        false
                    ), "マイカレンダー"
                ),
                onClick = {},
            )
        }
    }
}
