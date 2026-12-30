package com.example.kotonowa.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.impl.utils.forName
import com.example.kotonowa.domain.model.Calendar
import com.example.kotonowa.domain.model.MemberRole
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.CalendarRepository
import com.example.kotonowa.domain.repository.InviteRepository
import com.example.kotonowa.domain.repository.PushTokenRepository
import com.example.kotonowa.domain.repository.ScheduleRepository
import com.example.kotonowa.domain.repository.SelectedCalendarRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject

/**
 * カレンダー画面の頭脳。
 *
 * 画面（Composable）は「見た目を描くこと」だけを担当し、
 * 予定/タスクの取得・エラーの判断はすべてここが行う。
 *
 * ここが [ScheduleRepository] の管（Flow）を受け取り、
 * 流れてきた一覧を [CalendarUiState] に詰め替えて画面へ渡す。
 */
@HiltViewModel
class CalendarViewModel @Inject constructor(

    private val scheduleRepository: ScheduleRepository, //予定/タスクを出し入れする窓口
    private val authRepository: AuthRepository, //ログイン中のユーザーを知る窓口
    private val selectedCalendarRepository: SelectedCalendarRepository, // 選択中のカレンダーの掲示板（Step 33-A）
    private val calendarRepository: CalendarRepository, // ▼ のメニューに並べるカレンダーを読む窓口（Step 33-H）
    private val inviteRepository: InviteRepository, // 届いた招待の数を見張る窓口（Step 36-D）
    private val pushTokenRepository: PushTokenRepository, // プッシュ通知の宛先の登録係（Step 41）
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())

    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    /** ログイン中のユーザーの uid。マイカレンダー（個人）の id でもある（要件定義書 §4）。 */
    private val uid = authRepository.currentUser?.uid

    /**
     * 今表示しているカレンダーの id。掲示板が貼り替わるたびに入れ直すので `var`。
     * Step 33 までは `val calendarId = uid` の決め打ちだった。
     */
    private var calendarId: String? = uid

    private var observeJob: Job? = null

    /** 肩書きの見張り（Step 38）。カレンダーを切り替えたら前のカレンダーの見張りを止めるために持つ（observeJob と同じ）。 */
    private var roleJob: Job? = null

    init {
        // Step 55-F：自分が書き込めるカレンダーを 1 回読んでおく（写しのタスクのチェックを押せるか＝元のカレンダーに書き込めるか。Claude が書いた）
        viewModelScope.launch {
            val myUid = uid ?: return@launch
            val ids = runCatching { findWritableCalendars(calendarRepository, myUid) }.getOrDefault(
                emptyList()
            )
                .map { (calendarId, _) -> calendarId }
                .toSet()
            _uiState.update { it.copy(editableCalendarIds = ids) }
        }
        // 掲示板を見張る。StateFlow は collect した瞬間に「今貼ってある紙」を 1 回流してくれるので、
        // 最初の observeMonth もここから始まる（grammar §2-(121)）。
        viewModelScope.launch {
            selectedCalendarRepository.selected.collect { calendar ->
                // TODO(33-C-2) 誰の：この頭脳の calendarId に ／ 何をする：貼られたカレンダーの id を入れる。
                //              白紙（null）なら自分の uid（§4-⑮ の ?:）
                calendarId = calendar?.id ?: uid

                // TODO(33-C-2) 誰の：_uiState の ／ 何をする：calendarName を、貼られたカレンダーの名前に書き換える。
                //              白紙なら "マイカレンダー"（§4-⑮、§2-(58) の update）
                _uiState.update { it.copy(calendarName = calendar?.name ?: "マイカレンダー") }

                // ▼ のメニューの ✓ 用。白紙なら null のまま（selectedCalendarId は String? なので ?: は要らない）
                _uiState.update { it.copy(selectedCalendarId = calendar?.id) }

                // TODO(33-C-2) 誰の：この頭脳の observeMonth を ／ 何をする：今表示している月で呼び直す（＝購読の張り直し）
                observeMonth(_uiState.value.currentMonth)

                // TODO(38-A-2) 誰の：この頭脳の observeRole を ／ 何をする：貼られたカレンダーで呼ぶ（＝肩書きの見張りの張り直し）
                //   すぐ上の observeMonth の行と同じ考え方。渡すのは collect で受け取った calendar（白紙なら null のまま渡す）
                observeRole(calendar)
            }
        }

        // ▼ のメニューに並べるカレンダーも見張る（Step 33-H）
        observeCalendars()

        // 届いた招待の数も見張る（Step 36-D）。ただし確認済みの人だけ（Step 39）
        // TODO(39-D-4) 招待一覧の init（39-C-2）と同じ形。確認済みなら見張り、未確認なら UiState に「いいえ」を入れる
        if (authRepository.isEmailVerified) {
            observeInvites()
        } else {
            _uiState.update { it.copy(isEmailVerified = false) }
        }

        // この端末の宛先を名刺に登録する（Step 41）
        registerPushToken()
    }

    /**
     * 自分宛て・返事待ちの招待状を見張り、その**数だけ**を UiState に入れる（Step 36-D）。
     * 招待状の中身はホームでは使わない（一覧は 36-E の画面が自分で見張る）。
     * お手本はすぐ下の observeCalendars。形はほぼ同じ。
     */
    /**
     * この端末の宛先（FCM トークン）を、自分の名刺に登録する（Step 41）。
     * ホームはログイン・自動ログイン・サインアップのどれでも必ず通るので、ここで毎回呼ぶ。
     * 宛先は Firebase の都合で変わることがあるが、arrayUnion なので同じものは 2 つにならない。
     * 失敗しても予定は見られるので、結果は見ない（次にホームを開いたとき、また試す）。
     */
    private fun registerPushToken() {
        val myUid = uid ?: return
        viewModelScope.launch {
            // TODO(41-C-1) 誰の：宛先の登録係の ／ 何をする：自分（myUid）の名刺に、この端末の宛先を登録する
            pushTokenRepository.registerToken(myUid)
        }
    }

    private fun observeInvites() {
        // TODO(36-D-2-1) 誰の：ログイン中のユーザーの ／ 何を：メールアドレスを、小文字にして受け取る。無ければここで終わり
        //   uid の行（48 行目）と observeCalendars の 1 行目を合わせた形。email は String? なので ?. で繋ぐ（§4-⑮）
        //   小文字にするのは、招待状の宛先が小文字で保存されているため（35-D-3 / 35-F）
        val myEmail = authRepository.currentUser?.email?.lowercase() ?: return

        viewModelScope.launch {
            try {
                // TODO(36-D-2-2) 誰の：招待の窓口の ／ 何をする：自分宛ての招待状を見張り、流れてくるたびに「数」を UiState に入れる
                //   リストの数は .size（サイズ）で取れる。observeCalendars の collect の 3 行と同じ形
                inviteRepository.observeMyInvites(myEmail).collect { list ->
                    _uiState.update { it.copy(pendingInviteCount = list.size) }
                }
            } catch (e: CancellationException) {
                throw e   // 意図して取り止めた合図（grammar §2-(91)）。Exception より上に置く
            } catch (e: Exception) {
                // 点が出ないだけで、ホームの予定は読める。画面全体のエラーにはしない（observeCalendars と同じ）
            }
        }
    }

    /**
     * このカレンダーでの自分の肩書きを見張り、canEdit を UiState に入れる（Step 38）。
     *
     * マイカレンダー（null）には名簿が無いので、見張らずに「はい」。
     * 共有カレンダーは名簿（observeMembers）から自分の行を探す。オーナーが肩書きを変えると、その場で切り替わる。
     */
    private fun observeRole(calendar: Calendar?) {
        // 前のカレンダーの見張りを止める（observeMonth の先頭と同じ。grammar §2-(91)）
        roleJob?.cancel()

        if (calendar == null) {
            _uiState.update { it.copy(canEdit = true) }
            return
        }

        // 肩書きが分かるまでは「いいえ」にしておく。閲覧者の画面に一瞬「＋」が出るのを防ぐため
        _uiState.update { it.copy(canEdit = false) }

        val myUid = uid ?: return

        roleJob = viewModelScope.launch {
            try {
                calendarRepository.observeMembers(calendar.id).collect { members ->
                    // TODO(38-A-3) 名簿の中から自分の行を探し、その肩書きを取り出す。見つからなければ null
                    //   誰の：名簿の ／ 何をする：uid が自分と同じ「最初の 1 人」を探す（firstOrNull { }。§4-(110)）→ その人の role
                    //   見つからないことがあるので、role の前は ?.（§4-⑮）
                    val myRole = members.firstOrNull { member -> member.uid == myUid }?.role

                    // TODO(38-A-4) 書き換えてよいか ＝ 肩書きがオーナー「か」編集者（|| は「または」）
                    _uiState.update { it.copy(canEdit = myRole == MemberRole.OWNER || myRole == MemberRole.EDITOR) }
                }
            } catch (e: CancellationException) {
                throw e   // 意図して取り止めた合図（grammar §2-(91)）。Exception より上に置く
            } catch (e: Exception) {
                // 名簿を読めない（メンバーから外された等）。canEdit は「いいえ」のまま。予定の表示には影響しない
            }
        }
    }

    /**
     * 自分が入っている共有カレンダーを見張り、▼ のメニュー用に UiState へ入れる。
     * お手本は CalendarListViewModel.observeCalendars（Step 31）。月の移動とは関係ないので observeJob は使わない。
     */
    private fun observeCalendars() {
        val myUid = uid ?: return

        viewModelScope.launch {
            try {
                calendarRepository.observeMyCalendars(myUid).collect { list ->
                    _uiState.update { it.copy(calendars = list) }
                }
            } catch (e: CancellationException) {
                throw e   // 意図して取り止めた合図（grammar §2-(91)）。Exception より上に置く
            } catch (e: Exception) {
                // メニューに共有カレンダーが出ないだけで、ホームの予定は読める。
                // 画面全体のエラー（errorMessage）にはしない（ログアウトの瞬間の PERMISSION_DENIED もここに来る）
            }
        }
    }

    // ---- ▼ のメニュー（Step 33-H） -------------------------------------

    /** ▼ が押された。お手本は ScheduleEditViewModel.onReminderMenuOpen（Step 26）。 */
    fun openCalendarMenu() {
        _uiState.update { it.copy(isCalendarMenuOpen = true) }
        refreshEmailVerifiedState()
    }

    /**
     * 「確認済みか」を UiState に写す（Step 39）。init とメニューを開くたびに呼ぶ。
     *
     * 招待一覧で［確認しました］を押すと、端末のユーザー情報が新しくなる（39-A の reload）。
     * ホームの頭脳は生き残っているので、メニューを開いたときに写し直して気づく。
     * 未確認 → 確認済み に変わった瞬間に、招待の件数の見張りを始める
     * （未確認のうちに見張るとルールに断られて止まってしまうため、それまでは見張らない）。
     */
    private fun refreshEmailVerifiedState() {
        val wasVerified = _uiState.value.isEmailVerified
        val nowVerified = authRepository.isEmailVerified
        _uiState.update { it.copy(isEmailVerified = nowVerified) }

        if (nowVerified && !wasVerified) {
            observeInvites()
        }
    }

    /** メニューの外側や「戻る」が押された。 */
    fun closeCalendarMenu() {
        _uiState.update { it.copy(isCalendarMenuOpen = false) }
    }

    /**
     * メニューでカレンダーが選ばれた。`null` はマイカレンダー。
     * 掲示板に貼れば、上の init の collect が気づいて購読を張り直す（33-C の仕組みがそのまま動く）。
     */
    fun selectCalendar(calendar: Calendar?) {
        selectedCalendarRepository.select(calendar)
        // 選んでも自動では閉じないので、自分で閉じる（grammar §3-(107)）
        closeCalendarMenu()
    }

    /** Step 85：月・週・日の切り替え（Claude）。週・日にするときは、選んでいる日の月を読み込んでおく */
    fun setViewMode(mode: CalendarViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
        // 週・日で別の月へ進んでいて月に戻したときも、選んでいる日の月を出す
        followSelectedMonth()
    }

    /** Step 85：上の「＜」。月表示なら前の月、週なら 7 日前、日なら前の日（Claude） */
    fun showPrevious() = move(-1)

    /** Step 85：上の「＞」（Claude） */
    fun showNext() = move(1)

    private fun move(step: Long) {
        val state = _uiState.value
        when (state.viewMode) {
            CalendarViewMode.MONTH -> if (step < 0) showPreviousMonth() else showNextMonth()
            CalendarViewMode.WEEK -> selectDate(state.selectedDate.plusWeeks(step))
            CalendarViewMode.DAY -> selectDate(state.selectedDate.plusDays(step))
        }
    }

    /**
     * Step 85：選んでいる日が今読み込んでいる月と違えば、その月に切り替えて読み直す（Claude）。
     * 読み込む範囲は月の升目 6 週分（observeMonth）なので、選んでいる日の週は前後の月にはみ出しても全部入っている
     */
    private fun followSelectedMonth() {
        val state = _uiState.value
        val month = YearMonth.from(state.selectedDate)
        if (month != state.currentMonth) {
            _uiState.update { it.copy(currentMonth = month) }
            observeMonth(month)
        }
    }

    /** 前の月へ。升目の表示を変え、その月を購読し直す。 */
    fun showPreviousMonth() {
        val month = _uiState.value.currentMonth.minusMonths(1)
        _uiState.update { it.copy(currentMonth = month) }
        observeMonth(month)
    }

    /** 次の月へ。 */
    fun showNextMonth() {
        val month = _uiState.value.currentMonth.plusMonths(1)
        _uiState.update { it.copy(currentMonth = month) }
        observeMonth(month)
    }

    /** 升目の日付を選ぶ。下の一覧を絞るだけなので、購読は張り直さない。 */
    fun selectDate(date: LocalDate) {
        _uiState.update { it.copy(selectedDate = date) }
        // Step 85：週・日の表示で別の月へ進んだら、その月を読み直す（月の升目では選べるのが今の月だけなので何も起きない）
        if (_uiState.value.viewMode != CalendarViewMode.MONTH) followSelectedMonth()
    }


    /**
     * 今月の予定/タスクを監視し始める。
     */
    private fun observeMonth(month: YearMonth) {
        // TODO(33-C-3) calendarId は var になったので、一度 val に写してから使う（§4-(65) の var の項）
        val id = calendarId

        // ログインしていなければ id が無く、読み込みようがない
        if (id == null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "ログイン情報が取得できませんでした"
                )
            }
            return
        }

        val zone = ZoneId.systemDefault()

        // Step 85：月の升目と同じ 6 週分（日曜はじまり 42 日）を読む（Claude）。
        //   週表示で月をまたぐ週（12/27〜1/2 など）も、どちらの月を読んでいても全部入るようにするため
        val gridStart = month.atDay(1).minusDays((month.atDay(1).dayOfWeek.value % 7).toLong())
        val from = gridStart.atStartOfDay(zone).toInstant()
        val to = gridStart.plusDays(42).atStartOfDay(zone).toInstant()

        observeJob?.cancel()

        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        observeJob = viewModelScope.launch {
            try {
                // Step 67：マイカレンダーなら共有カレンダーのタスクも束ねた並び（itemsOfMonth。Claude）
                itemsOfMonth(id, from, to)
                    .collect { list ->
                        // Step 65：日付ごとに束ね、各日の先頭 3 件を印の文字にする（形は Claude。grammar §4-(180)）。
                        //   list は sortAt の順（observeItems の orderBy）で来るので、束ねたあとも各日の中は早い順のまま
                        // Step 66：タスクは下の棒で見せるので、印は予定だけにする（Claude が組み替えた。when の枝が要らなくなった）
                        val marks = list
                            // TODO(66-A-1) 予定（ScheduleItem.Event）だけを取り出す。お手本：47-A の filterIsInstance<String>()（型は < > に、( ) は空。grammar §4-(141)）
                            .filterIsInstance<ScheduleItem.Event>()
                            .groupBy { event -> event.startAt.atZone(zone).toLocalDate() }
                            .mapValues { (_, dayEvents) ->
                                dayEvents.take(MAX_MARKS_PER_DAY).map { event -> event.mark ?: "●" }
                            }

                        // Step 66：日付 → その日が期限のタスクの量（形は Claude。grammar §4-(181)）
                        val taskLoads = list
                            .filterIsInstance<ScheduleItem.Task>()
                            .groupBy { task -> task.dueAt.atZone(zone).toLocalDate() }
                            .mapValues { (_, dayTasks) ->
                                TaskLoad(
                                    // TODO(66-A-2) その日の未完了の数。並び.count { 1 つ分 -> 数えたいときに「はい」になる条件 }（grammar §4-(181)）
                                    //   「完了していない」は !task.isCompleted（21-A の !task.isCompleted と同じ）
                                    openCount = dayTasks.count { task -> !task.isCompleted },
                                    // TODO(66-A-3) その日の完了した数。すぐ上と同じ形で、条件だけ逆
                                    doneCount = dayTasks.count { task -> task.isCompleted },
                                )
                            }

                        _uiState.update { state ->
                            state.copy(
                                items = list,
                                marksByDate = marks,
                                taskLoadsByDate = taskLoads,
                                isLoading = false,
                            )
                        }
                    }
            } catch (e: CancellationException) {
                // 月を送ったときの observeJob?.cancel() で飛んでくる。
                // 失敗ではなく「意図して取り止めた」合図なので、握り潰さず上へ通す（grammar §2-(91)）。
                throw e
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "予定の読み込みに失敗しました"
                    )
                }
            }
        }
    }

    /**
     * Step 67：ある月の予定・タスクの管（束ねる形は Claude。grammar §2-(143)・§2-(182)）。
     *  - 共有カレンダーを開いているとき … そのカレンダーの分だけ（今までどおり）
     *  - マイカレンダーを開いているとき … マイカレンダーの全部 ＋ 入っている共有カレンダーの**タスクだけ**
     *    （自分の抱えているタスクの量を棒で見るため。共有カレンダーの予定は混ぜない）
     * 入っているカレンダーが増えたり減ったりしたら、見張りを張り直す（タスク一覧 Step 47 と同じ flatMapLatest）。
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun itemsOfMonth(id: String, from: Instant, to: Instant): Flow<List<ScheduleItem>> {
        val own: Flow<List<ScheduleItem>> = scheduleRepository.observeItems(id, from, to)
        val myUid = uid
        if (myUid == null || id != myUid) return own

        return calendarRepository.observeMyCalendars(myUid).flatMapLatest { calendars ->
            // 共有カレンダー 1 枚ずつの管
            val sharedTasks: List<Flow<List<ScheduleItem>>> = calendars.map { calendar ->
                scheduleRepository.observeItems(calendar.id, from, to)
                    // TODO(67-A-1) 流れてくる並び（items）から、タスク（ScheduleItem.Task）だけを取り出す
                    //   お手本：Step 66-A-1 の .filterIsInstance<ScheduleItem.Event>()（型だけ違う。ここは鎖ではなく items. から書く）
                    .map { items -> items.filterIsInstance<ScheduleItem.Task> ()}
                    // 外された直後などに 1 枚が読めなくなっても、全部を止めず「そのカレンダーは 0 件」として続ける（grammar §2-(182)）
                    .catch { emit(emptyList()) }
            }

            // 全部の管を 1 本に束ねる。lists[0] がマイカレンダー、その後ろが共有カレンダーたち
            combine(listOf(own) + sharedTasks) { lists ->
                val ownItems = lists.first()
                val sharedItems = lists.drop(1).flatten()

                // マイカレンダーに「写し」（Step 55）を入れてある共有のタスクは、二重に数えないよう元のほうを外す
                val copiedIds = ownItems.mapNotNull { item -> item.linkedFrom }.toSet()
                // TODO(67-A-2) 共有のタスク（item）のうち、id が copiedIds に入って「いない」ものだけ残す
                //   「入っていない」は !in（grammar §4-(93)。45-B の calendar.id !in mutedCalendarIds と同じ）
                val sharedWithoutCopied = sharedItems.filter { item -> item.id !in copiedIds }

                // 日時の順に並べ直す（各管の中は順番どおりだが、つなげると順番が崩れるため）
                (ownItems + sharedWithoutCopied).sortedBy { item ->
                    when (item) {
                        is ScheduleItem.Event -> item.startAt
                        is ScheduleItem.Task -> item.dueAt
                    }
                }
            }
        }
    }

    fun toggleCompleted(task: ScheduleItem.Task) {
        viewModelScope.launch {
            // Step 55-F：切り替えは共通の係 toggleTaskCompleted に任せる（写しなら元を切り替える。TaskCompletion.kt）
            // TODO(55-F-2) 誰の：この頭脳の（どの頭脳にも属さない関数なので、名前だけで呼べる）／ 何をする：toggleTaskCompleted を呼ぶ
            //   渡す 2 つ：予定の窓口〔箱〕scheduleRepository と、押されたタスク task。答えの封筒に、続けて .onFailure がつながる
            toggleTaskCompleted(scheduleRepository, task)
                .onFailure {
                    _uiState.update { it.copy(errorMessage = "更新できませんでした") }
                }
        }
    }
}

/** Step 65：升目 1 マスに並べる印の数の上限（4 件目からは省く） */
private const val MAX_MARKS_PER_DAY = 3
