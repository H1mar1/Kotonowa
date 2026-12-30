package com.example.kotonowa.presentation.calendar

import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.foundation.clickable
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import java.time.LocalTime
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.example.kotonowa.ui.theme.overdue
import java.util.Locale
import java.time.DayOfWeek
import com.example.kotonowa.ui.theme.sunday
import com.example.kotonowa.ui.theme.saturday
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.domain.model.MemberRole
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.ui.theme.KotonowaTheme
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * カレンダー画面。
 *
 * Phase2 前半は「今月の予定/タスクを縦に並べるだけ」の最小構成。
 * 月の升目（カレンダーらしい見た目）は後のステップで足す。
 *
 * 画面は [CalendarUiState] を見て描くだけで、
 * 取得やエラー判断は [CalendarViewModel] が行う。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    // Step 57：「＋」が押されたら、選んでいる日付を渡す（作成画面がその日で開く）
    onAddClick: (LocalDate) -> Unit,
    onItemClick: (String) -> Unit,
    onQuickEdit: (String) -> Unit,          // Step 84：行・升目の長押しで、すばやく編集の小窓（id の予定を直す）
    onQuickCreate: (LocalDate) -> Unit,     // Step 84：予定の無い日の長押しで、その日に作る小窓
    onQuickCreateAt: (LocalDate, LocalTime) -> Unit,   // Step 85：時間割の空きの長押しで、その日・その時刻から作る小窓
    onSetting: () -> Unit,
    onCreateCalendarClick: () -> Unit,     // ▼ のメニューの「＋ 新しいカレンダー」（Step 33-H）
    onManageCalendarsClick: () -> Unit,    // ▼ のメニューの「カレンダーの管理」（Step 33-H）
    onInvitesClick: () -> Unit,            // ▼ のメニューの「届いた招待」（Step 36-D）
    modifier: Modifier = Modifier,
    bottomBar: @Composable () -> Unit = {}, // 画面の下のタブ（Step 47-E。NavHost が MainBottomBar を渡す）
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        // TODO(47-E-5) 引数で受け取った下のタブを、Scaffold の bottomBar に渡す（TaskListScreen の Scaffold と同じ 1 行）
        bottomBar = bottomBar,
        topBar = {
            TopAppBar(
                // 「家族 ▼」を押すと、その場にカレンダーのメニューを開く（Step 33-H。grammar §3-(107)）
                title = {
                    // ボタンとメニューを同じ Box に入れる。メニューは「どのボタンから出たか」を Box で知る
                    Box {
                        TextButton(onClick = viewModel::openCalendarMenu) {
                            // Step 38-B：「名前 ▼」の行の下に「閲覧のみ」を足すため、縦に積む Column で包んだ。
                            //   上の段 ＝ Row（名前と ▼ の横並び）／ 下の段 ＝ 閲覧者のときだけ「閲覧のみ」
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // 名前と ▼ を別の Text に分けた（Step 36-D）。▼ にだけ赤い点を付けるため
                                    Text(
                                        text = uiState.calendarName,
                                        style = MaterialTheme.typography.titleLarge,   // バーの見出しと同じ大きさ
                                        color = MaterialTheme.colorScheme.onSurface,   // ボタンの色（primary）ではなく見出しの色
                                    )
                                    // ▼ の右上に赤い点を重ねる部品（grammar §3-(132)）
                                    BadgedBox(
                                        badge = {
                                            // TODO(36-D-3-1) 点を出す条件。誰の：状態の ／ 何か：招待の数が 0 より多いか
                                            //   Badge() は中身を書かないと「小さな赤い点」になる
                                            if (uiState.pendingInviteCount > 0) {
                                                Badge()
                                            }
                                        },
                                    ) {
                                        Icon(
                                            Icons.Filled.ArrowDropDown,
                                            contentDescription = "カレンダーを切り替える",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }

                                // TODO(38-B-1) 「閲覧のみ」を出す条件。誰の：状態の ／ 何か：書き換えて「よくない」とき
                                //   「〜ではない」は頭に ! を付ける（InviteListScreen の enabled = !isProcessing と同じ）
                                if (!uiState.canEdit) {
                                    Text(
                                        text = "閲覧のみ",
                                        style = MaterialTheme.typography.labelSmall,          // 名前より小さく
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,   // 名前より薄い色
                                    )
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = uiState.isCalendarMenuOpen,
                            onDismissRequest = viewModel::closeCalendarMenu,
                        ) {
                            // 先頭はマイカレンダー（掲示板の白紙＝null）
                            DropdownMenuItem(
                                text = { Text("マイカレンダー") },
                                leadingIcon = { CheckMark(visible = uiState.selectedCalendarId == null) },
                                onClick = { viewModel.selectCalendar(null) },
                            )

                            // 共有カレンダーを 1 つずつ（§4-(114)）
                            uiState.calendars.forEach { calendar ->
                                DropdownMenuItem(
                                    text = { Text(calendar.name) },
                                    leadingIcon = { CheckMark(visible = calendar.id == uiState.selectedCalendarId) },
                                    onClick = { viewModel.selectCalendar(calendar) },
                                )
                            }

                            HorizontalDivider()   // 区切り線（§3-(123)）

                            // 届いた招待（Step 36-D）。0 件なら行ごと出さない
                            // Step 39：未確認の人は件数を読めない（0 に見える）ので、確認を促す入口として行を出す
                            // TODO(39-D-5) 行を出す条件。「招待が 0 より多い」または「確認済みではない」（|| と !）
                            if (uiState.pendingInviteCount > 0 || !uiState.isEmailVerified) {
                                DropdownMenuItem(
                                    // 確認済みなら件数、未確認なら「要メール確認」（値を返す if。§5-(68)）
                                    text = {
                                        Text(
                                            if (uiState.isEmailVerified) "届いた招待(${uiState.pendingInviteCount})"
                                            else "届いた招待（要メール確認）"
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                    // TODO(36-D-3-4) 下の「カレンダーの管理」と同じ形。先にメニューを閉じてから、呼び鈴 onInvitesClick を鳴らす
                                    onClick = {
                                        viewModel.closeCalendarMenu()
                                        onInvitesClick()
                                    },
                                )
                            }

                            // 別の画面へ行く 2 つ。先にメニューを閉じておかないと、戻ってきたとき開いたままになる
                            DropdownMenuItem(
                                text = { Text("新しいカレンダー") },
                                leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                onClick = {
                                    viewModel.closeCalendarMenu()
                                    onCreateCalendarClick()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("カレンダーの管理") },
                                leadingIcon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                                onClick = {
                                    viewModel.closeCalendarMenu()
                                    onManageCalendarsClick()
                                },
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onSetting) {
                        Icon(Icons.Outlined.Settings, contentDescription = "設定")
                    }

                }

            )
        },
        floatingActionButton = {
            // TODO(38-B-2) 「＋」を出す条件。誰の：状態の ／ 何か：書き換えてよいとき（38-B-1 の逆。! は要らない）
            //   出さないときは何も描かない（Scaffold は空っぽの floatingActionButton を許す）
            if (uiState.canEdit) {
                FloatingActionButton(onClick = { onAddClick(uiState.selectedDate) }) {
                    Icon(Icons.Filled.Add, contentDescription = "予定・タスクを追加")
                }
            }
        },
    ) { innerPadding ->
        val message = uiState.errorMessage

        val zone = ZoneId.systemDefault()
        // Step 67：共有カレンダーの id → 名前の表（▼ のメニューに使っている一覧から作る。grammar §4-(173)。Claude）
        val sharedNames = uiState.calendars.associate { calendar -> calendar.id to calendar.name }
        // Step 84：ある日の予定・タスク（選んだ日の一覧と、升目の長押しの両方で使うので関数にした。Claude）
        fun itemsOn(day: LocalDate): List<ScheduleItem> = uiState.items.filter { item ->
            val date = when (item) {
                is ScheduleItem.Event -> item.startAt
                is ScheduleItem.Task -> item.dueAt
            }.atZone(zone).toLocalDate()
            date == day
        }
        val dayItems = itemsOn(uiState.selectedDate)

        // その行を書き換えてよいか（Step 38・55-F・67。行のチェックと長押しの両方で使うので関数にした。Claude）
        fun rowCanEdit(item: ScheduleItem): Boolean {
            val otherCalendarName = if (uiState.selectedCalendarId == null) sharedNames[item.calendarId] else null
            return when {
                item.linkedFrom != null -> item.linkedCalendarId in uiState.editableCalendarIds
                otherCalendarName != null -> item.calendarId in uiState.editableCalendarIds
                else -> uiState.canEdit
            }
        }

        // Step 84：長押しされた予定を開く。書き換えてよく、写しでなければ小窓で直す。それ以外は今までどおり詳細画面
        // TODO(84-A-5) 条件：この予定を書き換えてよい（rowCanEdit(item)）かつ 写しではない（item.linkedFrom が無し）
        //   「かつ」は &&、「無し」は == null。お手本：上の rowCanEdit の中の item.linkedFrom != null（ここは逆の ==）
        fun openQuickEdit(item: ScheduleItem) {
            if (rowCanEdit(item) && item.linkedFrom == null) onQuickEdit(item.id) else onItemClick(item.id)
        }

        // Step 84：升目の長押しで予定が何件もあったとき、どれを直すか選ぶ小窓の日付（無し＝閉じている）
        var chooserDate by rememberSaveable { mutableStateOf<LocalDate?>(null) }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Step 85：月・週・日の切り替え（予定／タスクの切り替えと同じ部品。Claude）
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                CalendarViewMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = uiState.viewMode == mode,
                        onClick = { viewModel.setViewMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = CalendarViewMode.entries.size),
                    ) { Text(mode.label) }
                }
            }

            // Step 85：週の頭（日曜。月の升目と同じ日曜はじまり）と、並べる日付
            val weekStart = uiState.selectedDate.minusDays((uiState.selectedDate.dayOfWeek.value % 7).toLong())
            val shownDays: List<LocalDate> = when (uiState.viewMode) {
                CalendarViewMode.MONTH -> emptyList()
                CalendarViewMode.WEEK -> (0L until 7L).map { weekStart.plusDays(it) }
                CalendarViewMode.DAY -> listOf(uiState.selectedDate)
            }

            MonthHeader(
                // Step 85：見出しと矢印の読み上げを、表示の種類に合わせる（Claude）
                title = when (uiState.viewMode) {
                    CalendarViewMode.MONTH -> "${uiState.currentMonth.year}年${uiState.currentMonth.monthValue}月"
                    CalendarViewMode.WEEK -> {
                        val end = weekStart.plusDays(6)
                        "${weekStart.year}年${weekStart.monthValue}月${weekStart.dayOfMonth}日〜" +
                            (if (end.monthValue != weekStart.monthValue) "${end.monthValue}月" else "") + "${end.dayOfMonth}日"
                    }
                    CalendarViewMode.DAY -> "${uiState.selectedDate.year}年" + uiState.selectedDate.format(SELECTED_DATE_FORMATTER)
                },
                unitLabel = uiState.viewMode.label,
                onPrevious = viewModel::showPrevious,
                onNext = viewModel::showNext,
            )

            if (uiState.viewMode != CalendarViewMode.MONTH) {
                // Step 85：週・日の時間割（Claude）。押したときの動きは月表示と同じ係を使う
                TimeGrid(
                    days = shownDays,
                    items = uiState.items,
                    selectedDate = uiState.selectedDate,
                    canCreate = uiState.canEdit,
                    // 週表示で日付を押したら、その日の日表示へ
                    onDayClick = { day ->
                        viewModel.selectDate(day)
                        viewModel.setViewMode(CalendarViewMode.DAY)
                    },
                    onItemClick = { item -> onItemClick(item.id) },
                    onItemLongClick = { item -> openQuickEdit(item) },
                    onEmptyLongClick = { day, time -> onQuickCreateAt(day, time) },
                    modifier = Modifier.weight(1f),
                )
            } else {

            WeekdayHeader()

            MonthGrid(
                month = uiState.currentMonth,
                selectedDate = uiState.selectedDate,
                marksByDate = uiState.marksByDate,
                taskLoadsByDate = uiState.taskLoadsByDate,
                onDateClick = viewModel::selectDate,
                // Step 84：升目の長押し。その日を選んでから、予定の件数で出し分ける
                onDateLongClick = { date ->
                    viewModel.selectDate(date)
                    val items = itemsOn(date)
                    // TODO(84-C-1) 件数で 3 つに分ける（条件だけの when。§5-(64)）
                    //   0 件 … 書き換えてよいカレンダー（uiState.canEdit）なら、その日に作る小窓（呼び鈴 onQuickCreate に date を添える）
                    //   1 件 … その 1 件（items.first()）を上の openQuickEdit で開く
                    //   それ以外 … 選ぶ小窓を開く（箱 chooserDate に date を入れる）
                    when {
                        items.isEmpty() -> if (uiState.canEdit) onQuickCreate(date)
                        items.size == 1 -> openQuickEdit(items.first())
                        else -> chooserDate = date
                    }
                },
            )

            // Step 63-C：升目と一覧の間に区切り線と「12月18日(金)」の見出し（区切り線と見出しの形は Claude）
            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
            Text(
                // TODO(63-C-1) 選んでいる日を文字にする。誰の：状態の選択中の日（uiState.selectedDate）を ／ 何をする：型紙で整える
                //   型紙は下の SELECTED_DATE_FORMATTER（Claude が用意）。お手本：Instant.toTimeText() の中の .format(TIME_FORMATTER)
                text = uiState.selectedDate.format(SELECTED_DATE_FORMATTER),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp),
            )

            Box(
                // TODO(63-C-2) 中身を寄せる場所。今は真ん中（Center）で、空の案内が画面の下の方に浮いていた。上の真ん中に寄せる
                //   Alignment の中の名前は Center / TopCenter / TopStart など（Alignment.CenterVertically と同じ「〜の」の形）
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                when {
                    uiState.isLoading -> CircularProgressIndicator()
                    message != null -> Text(message)
                    // Step 63-C：空の案内は控えめに（小さく・薄く・上に少し余白。形は Claude）
                    dayItems.isEmpty() -> Text(
                        text = "この日の予定はありません",
                        style = MaterialTheme.typography.bodyMedium,
                        // TODO(63-C-3) 文字の色。本文より薄い色（MaterialTheme.colorScheme の onSurfaceVariant。「閲覧のみ」の色と同じ）
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 24.dp),
                    )

                    // Step 80：区切り線のリストにしたので、行と行の間の余白はやめた（下だけ「＋」に隠れない余白）
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                    ) {
                        items(
                            items = dayItems,
                            key = { item -> item.id },
                        ) { item ->
                            // Step 67：マイカレンダーで見ている共有カレンダーのタスクなら、そのカレンダーの名前（それ以外は null）
                            // TODO(67-B-1) マイカレンダーを開いている（uiState.selectedCalendarId が null）なら、表 sharedNames を item.calendarId で引いた答え、
                            //   そうでなければ null。if を答えを返す式として使う（§5-㊳）。表を引くのは 65-C-2 と同じ 表[見出し]
                            //   マイカレンダー自身の予定は表に載っていない（id ＝ 自分の uid）ので、引いても null になる
                            val otherCalendarName = if(uiState.selectedCalendarId == null) sharedNames[item.calendarId] else null
                            ScheduleItemRow(
                                item = item,
                                onClick = { onItemClick(item.id) },
                                // TODO(84-A-6) 長押しされたら：上の openQuickEdit に、この行の予定（item）を渡して呼ぶ
                                //   お手本：すぐ上の onClick = { onItemClick(item.id) }（係と渡すものだけ違う）
                                onLongClick = { openQuickEdit(item) },
                                // Step 67：日時の後ろに「・school」のようにカレンダー名（タスク一覧 Step 47 と同じ引数）
                                calendarName = otherCalendarName,
                                onToggleCompleted = viewModel::toggleCompleted,
                                // TODO(38-B-5) 誰の：状態の ／ 何か：書き換えてよいか（38-B-2 と同じものをそのまま渡す）
                                // TODO(55-F-4) 写しなら（item.linkedFrom が無しでない）、元のカレンダー（item.linkedCalendarId）が
                                //   書き込めるカレンダーの集まり（uiState.editableCalendarIds）に入っているか。写しでなければ今までどおり uiState.canEdit
                                //   if を答えを返す式として使う（§5-㊳）。「入っているか」は in（§4-(93)）
                                // Step 67（Claude が when に組み替えた）：共有カレンダーのタスクなら、そのカレンダーに書き込めるか
                                // Step 84：中身は上の rowCanEdit へ引っ越した（長押しでも使うため。Claude）
                                canEdit = rowCanEdit(item),
                            )
                        }
                    }
                }
            }
            }   // Step 85：if (月表示でない) … else の終わり


        }

        // Step 84：升目の長押しで予定が何件もあったとき、どれを直すか選ぶ小窓（Claude。grammar §3-(159)）
        val chosen = chooserDate
        if (chosen != null) {
            ModalBottomSheet(onDismissRequest = { chooserDate = null }) {
                Text(
                    "${chosen.format(SELECTED_DATE_FORMATTER)}  どれを編集しますか？",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
                )
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(items = itemsOn(chosen), key = { item -> item.id }) { item ->
                        ScheduleItemRow(
                            item = item,
                            onClick = { chooserDate = null; openQuickEdit(item) },
                            onLongClick = { chooserDate = null; openQuickEdit(item) },
                            onToggleCompleted = viewModel::toggleCompleted,
                            canEdit = rowCanEdit(item),
                            calendarName = if (uiState.selectedCalendarId == null) sharedNames[item.calendarId] else null,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 一覧の 1 行。予定（Event）とタスク（Task）で表示を変える。
 *
 * Step 80（Claude）：タスク一覧（Step 73）と同じ、区切り線のリストの形にした（カードと「予定」「タスク未完了」のバッジをやめた）。
 * 左は予定なら印（Step 65。無ければ小さな丸）、タスクなら完了のチェック。題名の下に 🕒 日時と、あればカレンダー名。
 *
 * @param calendarName 日時の後ろに小さく出すカレンダー名（Step 67。マイカレンダーで共有カレンダーのタスクを見ているときだけ）
 */
@Composable
internal fun ScheduleItemRow(
    item: ScheduleItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,   // Step 84：長押し（すばやく編集）
    onToggleCompleted: (ScheduleItem.Task) -> Unit,
    // 完了チェックを押せるか（Step 38）。既定値は付けない（付けると渡し忘れてもビルドが通り、閲覧者でも押せるままになる）
    canEdit: Boolean,
    modifier: Modifier = Modifier,
    calendarName: String? = null,
) {
    val isDone = item is ScheduleItem.Task && item.isCompleted
    val whenText = when (item) {
        is ScheduleItem.Event ->
            if (item.allDay) "終日"
            else "${item.startAt.toTimeText()}～${item.endAt.toTimeText()}"

        is ScheduleItem.Task -> "期限 ${item.dueAt.toTimeText()}"
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Step 84：押す・長押しの両方を受け取る（grammar §3-(149)。50-D の吹き出しと同じ）
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 左の 48dp：タスクはチェック、予定は印（チェックと同じ幅にして、題名の頭をそろえる）
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                when (item) {
                    is ScheduleItem.Task -> Checkbox(
                        checked = item.isCompleted,
                        onCheckedChange = { onToggleCompleted(item) },
                        enabled = canEdit,
                    )

                    is ScheduleItem.Event -> {
                        val mark = item.mark
                        if (mark != null) {
                            Text(mark, style = MaterialTheme.typography.titleMedium)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                // Step 82：題名の右に、非公開なら小さな 🔒（Claude が Row に組み替えた）
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (isDone) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),   // 長い題名でも 🔒 が押し出されないように
                    )
                    // TODO(82-D-3) 出す条件：この行の予定（item）が非公開か（82-D-1 と同じ）
                    if (item.isPrivate) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = "非公開",
                            modifier = Modifier.padding(start = 4.dp).size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        // 日付は上の見出し（12月21日(月)）に出ているので、ここは時刻だけ
                        if (calendarName != null) "$whenText ・ $calendarName" else whenText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 52.dp),
            color = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}


// TODO(64-A) 曜日を日本語で出す。2 つ目に「日本語で」の印を渡す（すぐ下の SELECTED_DATE_FORMATTER と同じ。grammar §3-(178)）
private val DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M/d(E) HH:mm", Locale.JAPAN)

private fun Instant.toDisplayText(): String =
    atZone(ZoneId.systemDefault()).format(DISPLAY_FORMATTER)

private val TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")

private fun Instant.toTimeText(): String =
    atZone(ZoneId.systemDefault()).format(TIME_FORMATTER)

// TODO(64-A) 曜日を日本語で（CalendarScreen の 64-A と同じ）
private val DATE_FORMATTER = DateTimeFormatter.ofPattern("M/d(E)", Locale.JAPAN)

// Step 63-C：一覧の見出し「12月18日(金)」の型紙（Claude）。端末の言語が英語でも曜日を日本語で出すため Locale.JAPAN を渡す
private val SELECTED_DATE_FORMATTER = DateTimeFormatter.ofPattern("M月d日(E)", Locale.JAPAN)

private fun Instant.toDateText(): String =
    atZone(ZoneId.systemDefault()).format(DATE_FORMATTER)

/**
 * Preview 専用のサンプルデータ。
 *
 * エミュレータも Firestore も使わずに [ScheduleItemRow] の 4 パターンを確かめるために置く。
 * 時刻は `Instant.now()` ではなく固定値にする（実行するたびに表示が変わると比べられないため）。
 */
private val PREVIEW_ITEMS: List<ScheduleItem> = listOf(

    ScheduleItem.Event(
        id = "1",
        calendarId = "1",
        title = "テスト予定",
        description = null,
        createdBy = "1",
        startAt = Instant.parse("2026-08-14T05:00:00Z"),
        updatedAt = Instant.parse("2026-08-14T05:00:00Z"),
        endAt = Instant.parse("2026-08-14T06:00:00Z"),
        allDay = false,
    ),

    ScheduleItem.Event(
        id = "2",
        calendarId = "2",
        title = "お休み",
        description = null,
        createdBy = "1",
        startAt = Instant.parse("2026-08-14T05:00:00Z"),
        updatedAt = Instant.parse("2026-08-14T05:00:00Z"),
        endAt = Instant.parse("2026-08-14T06:00:00Z"),
        allDay = true,
    ),

    ScheduleItem.Task(
        id = "3",
        calendarId = "3",
        title = "レポート提出",
        description = null,
        createdBy = "3",
        dueAt = Instant.parse("2026-08-14T05:00:00Z"),
        updatedAt = Instant.parse("2026-08-14T05:00:00Z"),
        isCompleted = false,
    ),

    ScheduleItem.Task(
        id = "4",
        calendarId = "4",
        title = "ゴミ出し",
        description = null,
        createdBy = "4",
        dueAt = Instant.parse("2026-08-14T05:00:00Z"),
        updatedAt = Instant.parse("2026-08-14T05:00:00Z"),
        isCompleted = true,
    ),
)

@Preview(showBackground = true)
@Composable
private fun ScheduleItemRowPreview() {
    KotonowaTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PREVIEW_ITEMS.forEach { item ->
                ScheduleItemRow(
                    item = item,
                    onClick = {},
                    onLongClick = {},
                    onToggleCompleted = {},
                    canEdit = true,   // Preview は編集できる人の見た目（Claude が記入済み）
                )
            }
        }
    }
}

@Composable
private fun MonthHeader(
    title: String,
    unitLabel: String,   // Step 85：矢印の読み上げ「前の月」「前の週」「前の日」の「月・週・日」
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "前の$unitLabel",
                tint = MaterialTheme.colorScheme.primary,
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        IconButton(onClick = onNext) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "次の$unitLabel",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun WeekdayHeader(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth()) {
        listOf("日", "月", "火", "水", "木", "金", "土").forEach { label ->
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                // Step 63-B：日曜は赤・土曜は青・ほかはふつうの文字の色（値で分ける when。§5-(64)）
                // TODO(63-B-1) 日曜と土曜の色。MaterialTheme.colorScheme の sunday / saturday（Claude が ui/theme/WeekendColors.kt に用意）
                //   お手本：すぐ下の else の枝 MaterialTheme.colorScheme.onSurface
                color = when (label) {
                    "日" -> MaterialTheme.colorScheme.sunday
                    "土" -> MaterialTheme.colorScheme.saturday
                    else -> MaterialTheme.colorScheme.onSurface
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 月の升目。42 個（6 週 × 7 日）を作り、7 個ずつの段に配る。 */
@Composable
private fun MonthGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    marksByDate: Map<LocalDate, List<String>>,
    taskLoadsByDate: Map<LocalDate, TaskLoad>,   // Step 66
    onDateClick: (LocalDate) -> Unit,
    onDateLongClick: (LocalDate) -> Unit,   // Step 84
    modifier: Modifier = Modifier,
) {
    val shift = month.atDay(1).dayOfWeek.value % 7
    val today = LocalDate.now()


    val cells: List<LocalDate?> = (0 until 42).map { index ->
        val day = index - shift + 1
        if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
    }
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        cells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    DayCell(
                        date = date,
                        isSelected = date == selectedDate,
                        isToday = date == today,
                        // TODO(65-C-2) その日の印の並び。表 marksByDate を日付 date で引き、無ければ空の並び emptyList()
                        //   お手本：52-C の lastReadAt[roomId.readKey]（表[見出し]。grammar §4-(156)）と、?:（無ければ）
                        //   date は空の升目だと null だが、表に null の見出しは無いので引いても null が返るだけ（そのまま ?: へ）
                        marks = marksByDate[date] ?: emptyList(),
                        // TODO(66-B-1) その日のタスクの量。表 taskLoadsByDate を date で引く（無い日は null のまま渡す。DayCell が「棒なし」にする）
                        //   お手本：すぐ上の行（ただし ?: emptyList() は付けない）
                        taskLoad = taskLoadsByDate[date],
                        // 今日より前の日か。期限切れの赤に使う（Claude）
                        isPast = date != null && date.isBefore(today),
                        onClick = { if (date != null) onDateClick(date) },
                        // TODO(84-C-2) 長押しされたら：日付があれば（date が無しでなければ）onDateLongClick に date を添えて鳴らす
                        //   お手本：すぐ上の onClick の 1 行（呼び鈴だけ違う）
                        onLongClick = { if (date != null) onDateLongClick(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** 升目 1 個。日付が null なら空欄。 */
@Composable
private fun DayCell(
    date: LocalDate?,
    isSelected: Boolean,
    isToday: Boolean,
    marks: List<String>,   // Step 65：その日の印（0〜3 個）
    taskLoad: TaskLoad?,   // Step 66：その日が期限のタスクの量（無ければ null）
    isPast: Boolean,       // Step 66：今日より前の日か
    onClick: () -> Unit,
    onLongClick: () -> Unit,   // Step 84
    modifier: Modifier = Modifier,
) {
    // Step 84：TextButton は長押しを受け取れないので、押す・長押しの両方を受け取れる Box に替えた（Claude。grammar §3-(149)）。
    //   TextButton だったときの「中身を真ん中に」「押せない升目」も Box と combinedClickable で同じにしてある
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(60.dp)   // Step 66：棒の段のぶん 56 → 60dp（Claude）
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(enabled = date != null, onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // 選択中の日だけ丸く塗る（B-3）。選択していない日も透明な Surface を置いたままにして、
            // 選択した瞬間に升目の大きさが変わらないようにする。
            Surface(
                color = if (isSelected) MaterialTheme.colorScheme.primary
                else Color.Transparent,
                // Step 63-B：選択中は丸の上の白。それ以外は曜日で色を分ける（日曜＝赤・土曜＝青）
                // TODO(63-B-2) 日曜と土曜の枝。63-B-1 と同じ 2 つの色（日付が無い升目は date?. で null になり、else に入る）
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                else when (date?.dayOfWeek) {
                    DayOfWeek.SUNDAY -> MaterialTheme.colorScheme.sunday
                    DayOfWeek.SATURDAY -> MaterialTheme.colorScheme.saturday
                    else -> MaterialTheme.colorScheme.onSurface
                },
                shape = CircleShape,
                // 今日は枠線の丸で常に印を付ける（grammar §3-(97)）。
                // 選択中は塗りつぶしになるので、そのときは枠を出さない（同じ色の線が埋もれるため）。
                border = if (isToday && !isSelected) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = date?.dayOfMonth?.toString() ?: "",
                        style = MaterialTheme.typography.bodyMedium,

                        fontWeight = if (isToday) FontWeight.Bold
                        else FontWeight.Normal,
                    )
                }
            }
            // Step 66：タスクの量の棒（Claude が置いた）
            TaskLoadBar(load = taskLoad, isPast = isPast)
            // 点が無い日も空白を 1 文字置いて高さを揃える（空文字だと段の高さが変わる）。
            // 空白のときは色が見えないので、色の出し分けは不要。
            Text(
                // TODO(65-C-3) 印が 1 つも無ければ空白 " "、あれば並びを 1 つの文字につなげる（間に何も挟まない）
                //   お手本：51-C の listOf(me.uid, otherUid).sorted().joinToString("_")（"_" を挟む → ここは "" で何も挟まない）
                //   「空か」は 並び.isEmpty()
                text = if (marks.isEmpty()) " " else marks.joinToString(""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthHeaderPreview() {
    KotonowaTheme {
        Column {
            MonthHeader(title = "2026年9月", unitLabel = "月", onPrevious = {}, onNext = {})
            WeekdayHeader()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthGridPreview() {
    KotonowaTheme {
        Column {
            MonthHeader(title = "2026年9月", unitLabel = "月", onPrevious = {}, onNext = {})
            WeekdayHeader()
            MonthGrid(
                month = YearMonth.of(2026, 9),
                selectedDate = LocalDate.of(2026, 9, 13),
                marksByDate = mapOf(
                    LocalDate.of(2026, 9, 3) to listOf("●"),
                    LocalDate.of(2026, 9, 20) to listOf("🏥", "🍽️", "●"),
                ),
                // Step 66：棒の見本（1〜2 件・3〜4 件・5 件以上・全部完了・期限切れ）
                taskLoadsByDate = mapOf(
                    LocalDate.of(2026, 9, 8) to TaskLoad(openCount = 1, doneCount = 0),
                    LocalDate.of(2026, 9, 9) to TaskLoad(openCount = 3, doneCount = 1),
                    LocalDate.of(2026, 9, 10) to TaskLoad(openCount = 6, doneCount = 0),
                    LocalDate.of(2026, 9, 11) to TaskLoad(openCount = 0, doneCount = 2),
                    LocalDate.of(2026, 9, 1) to TaskLoad(openCount = 2, doneCount = 0),
                ),
                onDateClick = {},
                onDateLongClick = {},
            )
        }
    }
}

/**
 * ▼ のメニューの ✓。選ばれていない行でも**場所だけは取る**（中身を空にする）ので、
 * ✓ の有無で行の文字の位置がずれない（Step 24 で選択中でない日にも透明な Surface を置いたのと同じ考え方）。
 */
@Composable
private fun CheckMark(visible: Boolean) {
    // Step 80：文字の ✓ を絵に。選んでいない行も同じ 24dp の場所を空けて、名前の頭をそろえる（§3-(123)）
    Box(modifier = Modifier.size(24.dp)) {
        if (visible) {
            Icon(Icons.Filled.Check, contentDescription = "表示中", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

/**
 * Step 66：升目の数字の下の、タスクの量の棒（形と色は Claude）。
 * 未完了の数で太さを 3 段階に分け、期限切れは赤、全部完了はごく薄い細線。タスクが無い日（load が null）は何も描かない。
 * 棒が無い日も同じ高さの枠（TASK_BAR_AREA）を置き、升目ごとに段の高さがずれないようにする。
 */
@Composable
private fun TaskLoadBar(load: TaskLoad?, isPast: Boolean) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.height(TASK_BAR_AREA)) {
        if (load != null) {
            // 色：全部完了 → 薄い線の色／期限切れ（過ぎた日に未完了）→ 赤／それ以外 → さくら
            val color = when {
                load.openCount == 0 -> MaterialTheme.colorScheme.outlineVariant
                isPast -> MaterialTheme.colorScheme.overdue   // Step 72：暗いテーマでは濃い赤（ui/theme/WeekendColors.kt）
                else -> MaterialTheme.colorScheme.primary
            }
            // TODO(66-B-2) 太さ。上から順に試して最初に当てはまった 1 つ（条件だけの when。grammar §5-(64)）
            //   全部完了（未完了 0）→ 2.dp（Claude が書いた 1 本目）／5 件以上 → 8.dp ／3 件以上 → 5.dp ／それ以外（1〜2 件）→ 3.dp
            //   お手本：すぐ上の color の when（左に条件、-> の右に答え。最後は else）
            val thickness = when {
                load.openCount == 0 -> 2.dp
                load.openCount <= 2 -> 3.dp
                load.openCount <= 4 -> 5.dp
                else -> 8.dp
            }
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .height(thickness)
                    // 角を丸めた棒にする。RoundedCornerShape(50) は「高さの 50%（半分）の丸み」＝ 両端が半円（grammar §4-(181)）
                    .background(color, RoundedCornerShape(50)),
            )
        }
    }
}

/** Step 66：棒の段の高さ。いちばん太い棒（8dp）が収まる大きさ */
private val TASK_BAR_AREA = 10.dp
