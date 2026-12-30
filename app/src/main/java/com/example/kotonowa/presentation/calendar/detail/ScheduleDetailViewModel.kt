package com.example.kotonowa.presentation.calendar.detail

import com.example.kotonowa.domain.repository.ReminderSettingRepository
import com.example.kotonowa.presentation.calendar.toggleTaskCompleted
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.domain.model.MemberRole
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.domain.model.toLinkedCopy
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.CalendarRepository
import com.example.kotonowa.domain.repository.ChatRepository
import com.example.kotonowa.domain.repository.ReminderScheduler
import com.example.kotonowa.domain.repository.ScheduleRepository
import com.example.kotonowa.presentation.calendar.findLinkTargets
import com.google.android.play.core.integrity.g
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

/**
 * 予定/タスクの詳細画面の頭脳。
 *
 * 一覧の行から navigate されるとき、行き先のルートに itemId が埋め込まれている
 * （"schedule_detail/abc123"）。その abc123 を SavedStateHandle 経由で受け取り、
 * getItem で 1 件読み込んで画面に見せる。
 *
 * 削除できたら isDeleted を立てるだけ。画面遷移（一覧へ戻る）は知らない
 * ＝ ScheduleEditViewModel が isSaved を立てるだけなのと同じ分担。
 */
@HiltViewModel
class ScheduleDetailViewModel @Inject constructor(
    private val scheduleRepository: ScheduleRepository, // 予定/タスクを出し入れする窓口
    private val reminderScheduler: ReminderScheduler,
    // Step 83：自分のリマインダー設定（Claude）
    private val reminderSettingRepository: ReminderSettingRepository,
    private val authRepository: AuthRepository,         // 自分の uid を知る窓口（Step 38）
    private val calendarRepository: CalendarRepository, // 名簿（members）を見る窓口（Step 38）
    private val chatRepository: ChatRepository,         // 貼る先のトークを並べる窓口（Step 53-G。Claude が足した）
    savedStateHandle: SavedStateHandle, // NavHost が渡してくる「宛名付きメモ」
) : ViewModel() {

    // ルート "schedule_detail/{itemId}" の {itemId} に入っていた値。
    // 詳細画面は必ず itemId 付きで開かれるので、無かったらプログラムのバグ → checkNotNull で即落とす。
    private val itemId: String = checkNotNull(savedStateHandle["itemId"])

    /** 自分の uid。マイカレンダーの id でもある（CalendarViewModel の uid と同じ）。 */
    private val uid = authRepository.currentUser?.uid

    /** 肩書きの見張り（Step 38）。CalendarViewModel の roleJob と同じ。 */
    private var roleJob: Job? = null

    /**
     * 予定 1 件の見張り（Step 48）。削除する前に止めるために覚えておく。
     * 止めないと、消えた予定を見張り続けてルールに断られる（PERMISSION_DENIED）。
     */
    // TODO(48-A-1) すぐ上の roleJob と同じ形の箱を、名前 itemJob で作る（最初は「まだ見張っていない」＝ null）
    private var itemJob: Job? = null

    /** Step 55-E：元を作った人かを調べ終えた元の id（予定は編集のたびに流れてくるので、同じ元なら読み直さない。Claude が書いた） */
    private var checkedOriginalId: String? = null

    /** いま肩書きを見張っているカレンダーの id。同じカレンダーなら見張り直さないために覚えておく。 */
    private var roleCalendarId: String? = null

    private val _uiState = MutableStateFlow(ScheduleDetailUiState())
    val uiState: StateFlow<ScheduleDetailUiState> = _uiState.asStateFlow()

    // ViewModel が作られた直後に 1 回だけ走る。開いた瞬間に読み込みを始めたいのでここで呼ぶ。
    init {
        load()
        observeMyReminder()   // Step 83（Claude）
    }

    /**
     * Step 83：この予定の「自分のリマインダー」を見張って、通知の行に出す。
     * 行を押して変えると Firestore の付箋が書き換わり、ここに新しい分数が流れてくる（画面は頭脳の箱を読むだけ。Step 20 と同じ考え方）。
     * 付箋のルールは予定を見ないので、予定が消されてもこの見張りは断られない（Step 48 のような警告は出ない）。
     */
    private fun observeMyReminder() {
        viewModelScope.launch {
            try {
                reminderSettingRepository.observeMyReminder(itemId).collect { minutes ->
                    // TODO(83-E-1) 流れてきた分数 minutes を、UiState の箱 myReminder に入れる
                    //   お手本：load() の中の _uiState.update { it.copy(item = item, isLoading = false) }（copy の中は「項目名 = 値」）
                    _uiState.update { it.copy(myReminder = minutes) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // 読めなくても（ログアウト直後など）行が「通知なし」のままになるだけなので、何もしない（Claude）
            }
        }
    }

    /**
     * Step 83：通知の行で選んだ分数を、自分の付箋に貼って、この端末で予約し直す。
     * 閲覧者や写しを見ている人も使える（予定そのものは書き換えないので、ルールは「読める人なら」付箋を許す。83-B）。
     */
    fun onMyReminderChange(minutes: Int?) {
        val item = _uiState.value.item ?: return
        viewModelScope.launch {
            // TODO(83-E-2) 誰の：〔箱〕reminderSettingRepository の ／ 何をする：〔係〕setMyReminder で、この予定の id（itemId）と選んだ分数（minutes）を渡す
            //   お手本：83-D-5（編集画面の保存）と同じ形。答えの封筒に .onSuccess { } を続ける
            reminderSettingRepository.setMyReminder(itemId, minutes)
                .onSuccess {
                    // TODO(83-E-3) 貼れたら、この端末で予約し直す。誰の：〔箱〕reminderScheduler の ／ 何をする：〔係〕schedule（予定 item と分数 minutes）
                    //   「なし」（null）なら schedule の中で予約が取り消される（Step 26）
                    reminderScheduler.schedule(item, minutes)
                }
                .onFailure {
                    _uiState.update { it.copy(errorMessage = "リマインダーを変えられませんでした") }   // Claude
                }
        }
    }

    /** itemId の 1 件を読み込んで uiState.item に入れる。 */
    private fun load() {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        // TODO(48-A-2) 始めた見張り（launch の戻り値）を、箱 itemJob に入れておく（observeRole の roleJob = … と同じ形）
        itemJob = viewModelScope.launch {
            try {
                scheduleRepository.observeItem(itemId)
                    .collect { item ->
                        _uiState.update { it.copy(item = item, isLoading = false) }

                        // 予定が分かったら、その予定が置いてあるカレンダーでの肩書きを調べる（Step 38）。
                        // 削除されると null が流れてくるので、null でないときだけ
                        if (item != null) {
                            // TODO(38-C-2) 誰の：この頭脳の observeRole を ／ 何をする：この予定の置き場所（calendarId）で呼ぶ
                            //   ホームの 38-A-2 との違いは、渡すのが「カレンダー」ではなく「予定の calendarId（文字）」なこと
                            observeRole(item.calendarId)
                            // Step 55-E：写しなら、元を作ったのが自分かを調べる（Claude が書いた）
                            val from = item.linkedFrom
                            if (from != null) checkOriginalCreator(from)
                        }
                    }
            }
            // TODO(48-A-3) 止めた（cancel）ときの合図は失敗ではないので、投げ直す受け止め口を、下の catch より「上」に足す
            //   observeRole の 1 つ目の catch（catch (e: 〇〇) { throw e }）と同じ形。必ず Exception より上（順番が命。§6-㉕）
            //   ⚠️ これが無いと、削除の前に見張りを止めた瞬間、下の catch に入って「読み込めません」が出る（Step 23 の ⚠️）
            catch (e: CancellationException) {
                throw e   // 意図して取り止めた合図（grammar §2-(91)）。Exception より上に置く
            }
            catch (e: Exception) {
                // Step 53-D：見張りが失敗するのは、ほぼ「ルールに断られた（そのカレンダーのメンバーではない）」とき。
                // チャットに貼られたマイカレンダーの予定を相手が開いたときがこれ（要件定義書 §3.6）。
                // オフラインでは見張りは失敗せず、端末の中のキャッシュを返す（CLAUDE.md の「Firestore が繋がっていなくてもエラーにならない」）
                // ⚠️ item も null に戻す（53-H で分かった）。同じ端末で前に別のアカウントがこの予定を読んでいると、
                //   見張りは先に端末の中の写し（キャッシュ）を流してから、ルールに断られて失敗する。
                //   item を残すと「見られません」の上に題名・日時・メモがそのまま出てしまう
                _uiState.update {
                    it.copy(item = null, isLoading = false, errorMessage = "この予定は見られません（カレンダーのメンバーだけが見られます）")
                }
            }
        }
    }


    /** 写しの元を 1 回読んで、元を作ったのが自分かを UiState に入れる（Step 55-E。Claude が書いた） */
    private fun checkOriginalCreator(originalId: String) {
        if (originalId == checkedOriginalId) return
        checkedOriginalId = originalId
        viewModelScope.launch {
            scheduleRepository.getItem(originalId)
                .onSuccess { original -> _uiState.update { it.copy(isOriginalCreator = original.createdBy == uid) } }
        }
    }

    /**
     * このカレンダーでの自分の肩書きを見張り、canEdit を UiState に入れる（Step 38）。
     * お手本は CalendarViewModel.observeRole（38-A）。違いは 2 つだけ。
     *  ・受け取るのがカレンダーではなく calendarId（予定が知っているのは置き場所の id だけ）
     *  ・マイカレンダーかどうかを「null か」ではなく「id が自分の uid と同じか」で見分ける
     *    （Step 33 の決まり：マイカレンダーの id ＝ uid。ルールの canEdit の左側と同じ判定）
     */
    private fun observeRole(calendarId: String) {
        // 予定は編集されるたびに流れてくるが、置き場所は変わらない（ルールで禁止。Step 33-F）。
        // 同じカレンダーなら、もう見張っているので何もしない
        if (calendarId == roleCalendarId) return
        roleCalendarId = calendarId
        roleJob?.cancel()

        val myUid = uid ?: return

        // Step 72：題名の下に出すカレンダーの名前と色（Claude）。置き場所が変わったときだけ読む（この関数の先頭の門番のおかげ）
        loadCalendarInfo(calendarId, myUid)

        // TODO(38-C-3) マイカレンダーか。誰の：この予定の置き場所（calendarId）が ／ 何か：自分の uid（myUid）と同じか（==）
        if (calendarId == myUid) {
            _uiState.update { it.copy(canEdit = true) }
            return
        }

        roleJob = viewModelScope.launch {
            try {
                calendarRepository.observeMembers(calendarId).collect { members ->
                    // TODO(38-C-4) 名簿から自分の肩書き（38-A-3 とまったく同じ式）
                    val myRole = members.firstOrNull { member -> member.uid == myUid }?.role

                    // TODO(38-C-5) オーナー「か」編集者（38-A-4 とまったく同じ式）
                    _uiState.update { it.copy(canEdit = myRole == MemberRole.OWNER || myRole == MemberRole.EDITOR) }
                }
            } catch (e: CancellationException) {
                throw e   // 意図して取り止めた合図（grammar §2-(91)）。Exception より上に置く
            } catch (e: Exception) {
                // 名簿を読めない（外された等）。canEdit は「いいえ」のまま
            }
        }
    }

    /** Step 72：カレンダーの名前と色を 1 回読む（Claude）。読めなければ何も出さない */
    private fun loadCalendarInfo(calendarId: String, myUid: String) {
        if (calendarId == myUid) {
            _uiState.update { it.copy(calendarName = "マイカレンダー", calendarColor = null) }
            return
        }
        viewModelScope.launch {
            val calendar = calendarRepository.getCalendar(calendarId).getOrNull() ?: return@launch
            _uiState.update { it.copy(calendarName = calendar.name, calendarColor = calendar.color) }
        }
    }

    /**
     * Step 72：詳細画面のチェックでタスクの完了を切り替える（Claude）。ホーム・タスク一覧と同じ係 toggleTaskCompleted を使う。
     * 切り替わった結果は、1 件の見張り（load）が流してくる。
     */
    fun toggleCompleted() {
        val task = _uiState.value.item as? ScheduleItem.Task ?: return
        viewModelScope.launch {
            toggleTaskCompleted(scheduleRepository, task)
                .onFailure { _uiState.update { it.copy(errorMessage = "更新できませんでした") } }
        }
    }

    /**
     * ［トークに貼る］が押された（Step 53-G）。貼る先のトークを 1 回だけ読んで、小窓に並べる。
     *
     * 並べるのは、貼ってもルール（53-C）に断られないトークだけ（要件定義書 §3.6）。
     *  マイカレンダーの予定 … どのトークにも貼れる（全部出す）
     *  共有カレンダーの予定 … グループはそのカレンダーのトークだけ／DM は相手もそのカレンダーのメンバーのものだけ
     * 📎 の一覧（53-F の openPicker）の逆向き：あちらは「トーク → 予定」、こちらは「予定 → トーク」。
     */
    fun openPasteDialog() {
        val myUid = uid ?: return
        val item = _uiState.value.item ?: return
        _uiState.update { it.copy(isPasteDialogOpen = true, isPasteLoading = true, pasteTargets = emptyList()) }

        viewModelScope.launch {
            try {
                val groups = chatRepository.observeMyGroupChats(myUid).first()
                val directs = chatRepository.observeMyDirectChats(myUid).first()

                // マイカレンダーの予定か（id ＝ uid。observeRole の 38-C-3 と同じ見分け方）
                val isMyCalendar = item.calendarId == myUid

                // TODO(53-G-6) グループ：マイカレンダーの予定なら全部、そうでなければ「このトークのカレンダーが、予定の置き場所と同じ」ものだけ
                //   誰の：このグループ〔箱〕group の ／ id が、予定の calendarId（item.calendarId）と同じか。左の isMyCalendar || はそのまま
                //   53-F-3 の calendar.id == roomId.calendarId と同じ形（左右が入れ替わっただけ）
                val okGroups = groups.filter { group -> isMyCalendar || group.id == item.calendarId }

                // 予定のカレンダーのメンバーの uid（マイカレンダーなら読まなくてよいので空）。読めなければ空（DM は出ない）
                val memberUids: Set<String> =
                    if (isMyCalendar) emptySet()
                    else runCatching { calendarRepository.observeMembers(item.calendarId).first() }
                        .getOrDefault(emptyList())
                        .map { member -> member.uid }
                        .toSet()

                // TODO(53-G-7) DM：マイカレンダーの予定なら全部、そうでなければ「相手（chat.otherUid）が、メンバーの uid の集まり（memberUids）に入っている」ものだけ
                //   「〜の中にあるか」は in（左が 1 つ・右が集まり。grammar §4-(93)。45-B で左右を逆にしたところ）
                val okDirects = directs.filter { chat -> isMyCalendar || chat.otherUid in memberUids }

                // トーク一覧と同じく、最後の発言の新しい順（話していないトークは下。51-H の並べ方と同じ）
                val targets = (okGroups.map { group -> PasteTarget(ChatRoomId.Group(group.id), group.name, group.lastMessageAt) } +
                        okDirects.map { chat -> PasteTarget(ChatRoomId.Direct(chat.id), chat.otherName, chat.lastMessageAt) })
                    .sortedByDescending { target -> target.lastMessageAt ?: Instant.EPOCH }

                _uiState.update { it.copy(isPasteLoading = false, pasteTargets = targets) }
            } catch (e: CancellationException) {
                throw e   // 取り止めの合図は失敗ではない（grammar §2-(91)）
            } catch (e: Exception) {
                _uiState.update { it.copy(isPasteLoading = false, isPasteDialogOpen = false, errorMessage = "トークを読み込めませんでした") }
            }
        }
    }

    /**
     * ［ほかのカレンダーにも追加］が押された（Step 55-C）。入れ先の候補を 1 回だけ読んで、小窓に並べる。
     *
     * 候補は「自分が書き込めるカレンダー」（マイカレンダー・自分がオーナー／編集者の共有カレンダー）から、元のカレンダーを除いたもの。
     * それぞれ、写しの id（linkedCopyId）を 1 回読んで、もう入っているかを調べる。
     * 写しから開いた場合も、比べるのは元（toLinkedCopy と同じく、写しの写しを作らない）。
     */
    fun openCopyDialog() {
        val myUid = uid ?: return
        val item = _uiState.value.item ?: return
        _uiState.update {
            it.copy(isCopyDialogOpen = true, isCopyLoading = true, copyTargets = emptyList(), copyMessage = null, copyReminder = null)
        }

        // 元の id とカレンダー（自分が写しなら印の先。toLinkedCopy の 55-A-4 と同じ考え方）
        val originalId = item.linkedFrom ?: item.id
        val originalCalendarId = item.linkedCalendarId ?: item.calendarId

        viewModelScope.launch {
            try {
                // 入れられるカレンダーを集める（55-D で LinkTargets.kt の findLinkTargets へ引っ越した。55-C-2・3 で書いた式はそちらにある）
                val targets = findLinkTargets(calendarRepository, scheduleRepository, myUid, originalId, originalCalendarId)

                _uiState.update { it.copy(isCopyLoading = false, copyTargets = targets) }
            } catch (e: CancellationException) {
                throw e   // 取り止めの合図は失敗ではない（grammar §2-(91)）
            } catch (e: Exception) {
                _uiState.update { it.copy(isCopyLoading = false, isCopyDialogOpen = false, errorMessage = "カレンダーを読み込めませんでした") }
            }
        }
    }

    /** 小窓のリマインダーが選ばれた（Step 55-C。Claude が書いた） */
    fun onCopyReminderChange(minutes: Int?) {
        _uiState.update { it.copy(copyReminder = minutes) }
    }

    /**
     * 小窓で入れ先が押された（Step 55-C）。その入れ先に写しを作る。小窓は開いたまま（続けてほかにも入れられる）。
     */
    fun addCopy(calendarId: String) {
        val myUid = uid ?: return
        val state = _uiState.value
        val item = state.item ?: return

        viewModelScope.launch {
            // TODO(55-C-4) 写しを作る：誰の：この予定〔箱〕item の ／ 何をする：写しを作る〔係〕toLinkedCopy（55-A）
            //   渡す 3 つ：入れ先 calendarId・入れた人 myUid・小窓で選んだリマインダー state.copyReminder
            val copy = item.toLinkedCopy(calendarId, myUid)   // Step 83：リマインダーは写しに持たせず、下で自分の分として置く
            scheduleRepository.addItem(copy)
                .onSuccess {
                    // TODO(55-C-5) 写しのリマインダーを予約する：誰の：リマインダーの係〔箱〕reminderScheduler の ／ 何をする：予約する〔係〕schedule（写し copy を渡す）
                    //   delete() の onSuccess の reminderScheduler.cancel(itemId) と同じ形（係と渡すものが違う）。「なし」なら schedule の中で予約しない（Step 26）
                    // Step 83：写しのリマインダーを「入れた人（自分）の分」として置いてから予約する（Claude）
                    reminderSettingRepository.setMyReminder(copy.id, state.copyReminder)
                    reminderScheduler.schedule(copy, state.copyReminder)
                    // 押した入れ先を「入っています」にして、一言を出す（Claude が書いた）
                    val name = state.copyTargets.firstOrNull { target -> target.calendarId == calendarId }?.name ?: ""
                    _uiState.update {
                        it.copy(
                            copyTargets = it.copyTargets.map { target ->
                                if (target.calendarId == calendarId) target.copy(alreadyLinked = true) else target
                            },
                            copyMessage = "「$name」に入れました",
                        )
                    }
                }
                .onFailure { _uiState.update { it.copy(copyMessage = "入れられませんでした") } }
        }
    }

    /** ［ほかのカレンダーにも追加］の小窓を閉じる（Step 55-C。Claude が書いた） */
    fun closeCopyDialog() {
        _uiState.update { it.copy(isCopyDialogOpen = false) }
    }

    /** 小窓の外・［やめる］が押された／貼る先が選ばれた（Step 53-G。Claude が書いた） */
    fun closePasteDialog() {
        _uiState.update { it.copy(isPasteDialogOpen = false) }
    }

    /** itemId の 1 件を削除する。成功したら isDeleted を立てる（画面がそれを見て戻る）。 */
    fun delete() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true, errorMessage = null) }

        // TODO(48-A-4) 消す前に、予定の見張りを止める。誰の：箱 itemJob の ／ 何をする：止める（まだ無いかもしれないので ?.）
        itemJob?.cancel()

        viewModelScope.launch {
            scheduleRepository.deleteItem(itemId)
                .onSuccess {
                    reminderScheduler.cancel(itemId)
                    _uiState.update { it.copy(isDeleting = false, isDeleted = true) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            errorMessage = "削除できませんでした"
                        )
                    }
                    // TODO(48-A-5) 消せなかった＝予定はまだある。止めた見張りを始め直す（init で呼んでいるのと同じ関数を呼ぶ）
                    load()
                }
        }
    }

}