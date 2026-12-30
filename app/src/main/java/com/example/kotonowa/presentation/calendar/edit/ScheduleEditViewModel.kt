package com.example.kotonowa.presentation.calendar.edit

import com.example.kotonowa.domain.repository.ReminderSettingRepository
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.domain.model.linkedCopyId
import com.example.kotonowa.domain.model.toLinkedCopy
import com.example.kotonowa.domain.model.toOriginalOf
import com.example.kotonowa.domain.model.withoutLink
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.CalendarRepository
import com.example.kotonowa.domain.repository.PlaceSearchRepository
import com.example.kotonowa.domain.repository.ReminderScheduler
import com.example.kotonowa.domain.repository.ScheduleRepository
import com.example.kotonowa.domain.repository.SelectedCalendarRepository
import com.example.kotonowa.presentation.calendar.findLinkTargets
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject

/**
 * 予定/タスクの作成画面の頭脳。
 *
 * 画面（Composable）は入力欄を描いて「変わったよ」と伝えるだけで、
 * 入力の保持・保存・エラー判断はすべてここが行う。
 *
 * 保存すると [ScheduleRepository] 経由で Firestore に書き込まれ、
 * 一覧側（CalendarViewModel）が購読している Flow に自動で流れる。
 * つまり保存後に一覧を読み直す処理は要らない。
 */
@HiltViewModel
class ScheduleEditViewModel @Inject constructor(

    private val scheduleRepository: ScheduleRepository, // 予定/タスクを出し入れする窓口
    private val authRepository: AuthRepository, // ログイン中のユーザーを知る窓口
    private val savedStateHandle: SavedStateHandle,
    private val reminderScheduler: ReminderScheduler,
    private val selectedCalendarRepository: SelectedCalendarRepository, // 選択中のカレンダーの掲示板（Step 33-A）
    private val calendarRepository: CalendarRepository, // 入れられるカレンダーを集める（Step 55-D。Claude が足した）
    private val placeSearchRepository: PlaceSearchRepository, // 場所の文字と地図上の点を行き来する窓口（Step 81-D-2。Claude が足した）
    // TODO(83-D-1) Step 83：自分のリマインダー設定の窓口〔型〕ReminderSettingRepository を受け取る（箱の名前は reminderSettingRepository）
    //   お手本：すぐ上の行（private val 〔箱〕: 〔型〕,）。private val を忘れると、下の係から使えない（53-F で踏んだところ）
    private val reminderSettingRepository: ReminderSettingRepository,
) : ViewModel() {


    private val _uiState = MutableStateFlow(ScheduleEditUiState())
    val uiState: StateFlow<ScheduleEditUiState> = _uiState.asStateFlow()

    /**
     * ログイン中のユーザーの uid。予定の `createdBy`（誰が作ったか）に使う。
     * Step 33-D で `calendarId` から改名した。Phase 3 では「置き場所（calendarId）」と
     * 「作った人（createdBy）」が別の値になるので、この名前のままだと取り違える（Step 19-D の ⚠️）。
     */
    private val uid = authRepository.currentUser?.uid

    private val itemId: String? = savedStateHandle["itemId"]

    /**
     * Step 57：ホームで選んでいた日付（「＋」から来たときだけ。住所の ?date= から受け取る）。
     * 住所には "2026-12-14" の形の文字で入っているので、LocalDate.parse で日付に戻す（grammar §4-(167)）
     */
    private val initialDate: LocalDate? =
        savedStateHandle.get<String>("date")?.let { LocalDate.parse(it) }

    /** Step 85：時間割の空きを長押しして来たときの始まりの時刻（住所の &time=09:00。無ければ今までどおり） */
    private val initialTime: LocalTime? =
        savedStateHandle.get<String>("time")?.let { LocalTime.parse(it) }

    private var originalItem: ScheduleItem? = null

    /** Step 55-E：写しの編集で、「元の予定も書き換えますか？」の答えを待っている間の、入力どおりの写し（Claude が書いた） */
    private var pendingCopy: ScheduleItem? = null

    init {
        if (itemId != null) {
            _uiState.update { it.copy(isEditMode = true) }   // Step 72：上のバーの題名用（Claude）
            load(itemId)
        } else {
            // Step 57：選んでいた日付で開く。時刻は今までどおり（今の次の正時〜1 時間・期限は 23:59）。日付だけ差し替える
            if (initialDate != null) {
                _uiState.update {
                    it.copy(
                        startDate = initialDate,
                        endDate = initialDate,
                        dueDate = initialDate
                    )
                }
            }
            // Step 85：時刻もあれば、そこから 1 時間（23 時台なら終わりは 23:59。日をまたぐと「開始 < 終了」の確かめに引っかかるため）
            if (initialTime != null) {
                val end = if (initialTime.hour == 23) LocalTime.of(23, 59) else initialTime.plusHours(1)
                _uiState.update { it.copy(startTime = initialTime, endTime = end) }
            }
            // Step 82：作成するときは、掲示板に共有カレンダーが貼ってあれば非公開にできる（白紙＝マイカレンダーなら出さない。Claude）
            _uiState.update { it.copy(canBePrivate = selectedCalendarRepository.selected.value != null) }
            // Step 55-D：作成するとき。置き場所は掲示板のカレンダー（無ければマイカレンダー）。まだ保存していないので、どれも「入っていない」
            val myUid = uid
            if (myUid != null) loadLinkTargets(
                null,
                selectedCalendarRepository.selected.value?.id ?: myUid
            )
        }
    }

    /**
     * 「ほかのカレンダーにも入れる」の候補を読む（Step 55-D。Claude が書いた）。
     * もう入っているものには、最初からチェックを付けておく（外すと、保存したときに写しを外す）
     */
    private fun loadLinkTargets(originalId: String?, originalCalendarId: String) {
        val myUid = uid ?: return
        viewModelScope.launch {
            val targets = runCatching {
                findLinkTargets(
                    calendarRepository,
                    scheduleRepository,
                    myUid,
                    originalId,
                    originalCalendarId
                )
            }.getOrDefault(emptyList())   // 読めなくても予定の作成・編集はできるので、欄を出さないだけ
            _uiState.update { state ->
                state.copy(
                    linkTargets = targets,
                    checkedLinkIds = targets.filter { target -> target.alreadyLinked }
                        .map { target -> target.calendarId }.toSet(),
                )
            }
        }
    }

    /** 「ほかのカレンダーにも入れる」のチェックが押された（Step 55-D） */
    fun onLinkTargetToggle(calendarId: String) {
        _uiState.update { state ->
            // TODO(55-D-2) チェックを反転した集まりを作る：今の集まり（state.checkedLinkIds）に calendarId が
            //   入っていれば（in。§4-(93)）取り除き（集まり - 1 つ）、入っていなければ足す（集まり + 1 つ）。if を答えを返す式として使う（§5-㊳）
            //   〔集まり〕+ 〔1 つ〕／〔集まり〕-〔1 つ〕は、1 つ増えた・減った新しい集まりを作る（§4-(153) の「並び + 並び」の仲間）
            state.copy(
                checkedLinkIds = if (calendarId in state.checkedLinkIds) state.checkedLinkIds - calendarId
                else state.checkedLinkIds + calendarId
            )
        }
    }

    /**
     * Step 83：この予定の「自分のリマインダー」を読んで、入力欄に入れる（編集モードのとき load から呼ぶ）。
     * リマインダーは予定の中ではなく、予定の下の自分の付箋（reminders/{uid}）にある。
     */
    private fun loadMyReminder(itemId: String) {
        viewModelScope.launch {
            // TODO(83-D-2) 誰の：リマインダー設定の窓口〔箱〕reminderSettingRepository の ／ 何をする：〔係〕getMyReminder(itemId) で読み、封筒を開ける
            //   お手本：83-C-3（ReminderWorker）の val minutesBefore = … の右側と同じ
            val minutes = reminderSettingRepository.getMyReminder(itemId).getOrNull()
            // TODO(83-D-3) 入力欄の箱 reminderMinutesBefore を minutes に差し替える
            //   お手本：onReminderChange の _uiState.update { it.copy(reminderMinutesBefore = value, …) }（copy の中は「項目名 = 値」）
            _uiState.update { it.copy(reminderMinutesBefore = minutes) }
        }
    }

    private fun load(itemId: String) {
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            scheduleRepository.getItem(itemId)
                .onSuccess { item ->
                    originalItem = item
                    val zone = ZoneId.systemDefault()
                    // Step 55-D：ふつうの予定（写しではない）の編集なら、入れ先の候補と、もう入っているかを読む（Claude が書いた）
                    if (item.linkedFrom == null) loadLinkTargets(item.id, item.calendarId)
                    // Step 83：自分のリマインダーを入力欄に入れる（写しでも、ふつうの予定でも）
                    // TODO(83-D-4) すぐ上で作った〔係〕loadMyReminder を、この予定の id で呼ぶ。お手本：1 行上の loadLinkTargets(item.id, …)
                    loadMyReminder(item.id)
                    // Step 82：スイッチを出すのは「共有カレンダー（置き場所が自分の uid でない）・作ったのが自分・写しではない」とき（Claude）
                    val canBePrivate =
                        item.calendarId != uid && item.createdBy == uid && item.linkedFrom == null

                    _uiState.update {
                        when (item) {
                            is ScheduleItem.Event -> it.copy(
                                isLoading = false,
                                itemType = ScheduleItemType.EVENT,
                                title = item.title,
                                description = item.description ?: "",
                                // Step 83：リマインダーは予定ではなく自分の設定から読む（83-D の loadMyReminder）
                                isEditingCopy = item.linkedFrom != null,   // Step 55-E（Claude が書いた）
                                // TODO(65-B-3) 保存されていた印を入力欄に戻す（戻さないと、編集して保存したとき印が消える。55-E-1 と同じ不具合になる）
                                //   お手本：description = item.description ?: "" などの行
                                mark = item.mark,
                                // TODO(81-D-1-c) 保存されていた場所の文字を入力欄に戻す。場所が無い予定もあるので「無ければ空の文字」
                                //   誰の：この予定（item）の場所（place）の名前（name）を。place は無いこともあるので「あれば、その」（§4-㊻）
                                //   お手本：5 行上の description = item.description ?: ""
                                placeName = item.place?.name ?: "",
                                // 点も戻す（Claude）。戻さないと、編集して保存したときに点が消えて地図が出なくなる
                                placeLatitude = item.place?.latitude,
                                placeLongitude = item.place?.longitude,
                                // TODO(82-C-2) 保存されていた「非公開か」をスイッチに戻す（戻さないと、編集して保存したとき公開に戻ってしまう。55-E-1 と同じ不具合）
                                //   お手本：上の mark = item.mark
                                isPrivate = item.isPrivate,
                                canBePrivate = canBePrivate,   // Step 82（Claude）

                                allDay = item.allDay,
                                startDate = item.startAt.atZone(zone).toLocalDate(),
                                startTime = item.startAt.atZone((zone)).toLocalTime(),
                                endDate = item.endAt.atZone(zone).toLocalDate(),
                                endTime = item.endAt.atZone(zone).toLocalTime(),
                            )

                            is ScheduleItem.Task -> it.copy(
                                isLoading = false,
                                itemType = ScheduleItemType.TASK,
                                title = item.title,
                                description = item.description ?: "",
                                // Step 55-E：もともとの不具合の直し（Claude が書いた。55-E-1 のお手本）
                                // Step 83：リマインダーは予定ではなく自分の設定から読む（83-D の loadMyReminder）
                                isEditingCopy = item.linkedFrom != null,
                                isPrivate = item.isPrivate,     // Step 82（Claude。82-C-2 のタスク版）
                                canBePrivate = canBePrivate,

                                dueDate = item.dueAt.atZone(zone).toLocalDate(),
                                dueTime = item.dueAt.atZone(zone).toLocalTime(),
                            )
                        }

                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "データの読み込みに失敗しました"
                        )
                    }
                }
        }
    }

    fun onItemTypeChange(value: ScheduleItemType) {
        _uiState.update {
            it.copy(
                itemType = value,
                allDay = it.allDay && value == ScheduleItemType.EVENT
            )
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value) }
    }

    fun onAllDayChange(value: Boolean) {
        _uiState.update { it.copy(allDay = value) }
    }

    /** Step 82：非公開のスイッチが切り替えられた */
    fun onPrivateChange(value: Boolean) {
        // TODO(82-C-3) 状態の isPrivate を、届いた value に入れ替える
        //   お手本：すぐ上の onAllDayChange の 1 行
        _uiState.update { it.copy(isPrivate = value) }
    }

    /**
     * Step 81：場所の文字が打たれた。
     * 文字を変えたら、前の点（🔍 や地図で決めた緯度・経度）は**消す**。
     * 「渋谷駅」の点のまま「新宿駅」と打ち直すと、名前と地図のピンが食い違うため。
     */
    fun onPlaceNameChange(value: String) {
        // TODO(81-D-1-b) 状態の箱を 3 つまとめて書き換える。placeName は打たれた value、点の 2 つ（placeLatitude / placeLongitude）は null
        //   お手本：すぐ上の onDescriptionChange の中身。copy の ( ) の中に「項目名 = 値」を , で 3 つ並べる（§7-㉗）
        // Step 81-D-2：前に探した結果の一言（placeSearchMessage）も消す（Claude が足した。文字が変わったら古い結果は当てはまらない）
        _uiState.update {
            it.copy(
                placeName = value,
                placeLatitude = null,
                placeLongitude = null,
                placeSearchMessage = null
            )
        }
    }

    /**
     * Step 81-D-2：🔍 が押された。入力欄の文字から、地図上の点を探す。
     *
     * 流れ：門番 →「探しています」を立てる → 窓口に頼む（待つ）→ 見つかった／見つからない／失敗 で状態を書き換える。
     * save() と同じ形（門番 → isSaving → launch → onSuccess / onFailure）。
     */
    fun searchPlace() {
        val state = _uiState.value
        val name = state.placeName.trim()
        // TODO(81-D-2-c) 門番。「文字が空（空白だけ）」か「もう探している途中」なら、何もせずに帰る
        //   〔箱〕name が空か：name.isBlank() ／ 探している途中か：〔箱〕state の isSearchingPlace。2 つを「または」（||）でつなぐ
        //   お手本：save() の先頭の門番 if (state.isSaving) return（1 行で完結させる。Step 50-C の ⚠️）
        if (name.isBlank() || state.isSearchingPlace) return

        _uiState.update { it.copy(isSearchingPlace = true, placeSearchMessage = null) }
        viewModelScope.launch {
            placeSearchRepository.findPoint(name)
                .onSuccess { place ->
                    _uiState.update {
                        when {
                            // 探している間に文字が打ち直されたら、古い答えは捨てる（今の欄の文字の点ではないため。Claude）
                            it.placeName.trim() != name -> it.copy(isSearchingPlace = false)
                            place == null -> it.copy(
                                isSearchingPlace = false,
                                placeSearchMessage = "地図で見つかりませんでした。文字だけで保存できます"
                            )
                            // TODO(81-D-2-d) 見つかった。点の 2 つの箱に、見つかった場所カード（place）の緯度・経度を入れ、「探しています」を下ろす
                            //   誰の：〔箱〕place の latitude / longitude ／ 下ろす：isSearchingPlace は「いいえ」
                            //   お手本：すぐ上の行の it.copy(…)。「項目名 = 値」を , で 3 つ並べる（§7-㉗）
                            else -> it.copy(
                                placeLatitude = place.latitude,
                                placeLongitude = place.longitude,
                                isSearchingPlace = false
                            )
                        }
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSearchingPlace = false,
                            placeSearchMessage = "場所を探せませんでした。通信を確かめてください"
                        )
                    }
                }
        }
    }

    /** Step 81-D-3：［🗺 地図で選ぶ］が押された。小窓を開き、ピンは「今決まっている点」から始める（無ければピンなし） */
    fun openPlacePicker() {
        // TODO(81-D-3-b) 状態の箱を 3 つまとめて書き換える
        //   isPlacePickerOpen は「はい」、pickerLatitude には今決まっている点の緯度（it.placeLatitude）、pickerLongitude には経度（it.placeLongitude）
        //   お手本：onPlaceNameChange の中身（copy の ( ) に「項目名 = 値」を , で並べる。§7-㉗）。今回は値の側に it. が付く
        _uiState.update {
            it.copy(
                isPlacePickerOpen = true,
                pickerLatitude = it.placeLatitude,
                pickerLongitude = it.placeLongitude
            )
        }
    }

    /** Step 81-D-3：地図が押された。ピンをそこへ動かすだけ（まだ決めない） */
    fun onPickerPointChange(latitude: Double, longitude: Double) {
        // TODO(81-D-3-c) ピンの 2 つの箱（pickerLatitude / pickerLongitude）を、押された所（引数の latitude / longitude）にする
        //   お手本：すぐ上の openPlacePicker（今度は 2 つ。値は it. ではなく、この係が受け取った〔箱〕）
        _uiState.update { it.copy(pickerLatitude = latitude, pickerLongitude = longitude) }
    }

    /** Step 81-D-3：× ／ 端末の「戻る」。小窓を閉じるだけ。決まった点（placeLatitude / placeLongitude）は変えない（Claude） */
    fun dismissPlacePicker() {
        _uiState.update { it.copy(isPlacePickerOpen = false) }
    }

    /**
     * Step 81-D-3：［この場所にする］。ピンを「決まった点」にし、住所の文字を逆に引いて欄に入れる。
     * 文字の引き当てには時間がかかるので、その間は 🔍 と同じく欄の右をぐるぐるにする（isSearchingPlace）。
     */
    fun confirmPickedPlace() {
        val state = _uiState.value
        val latitude = state.pickerLatitude ?: return     // ピンが無いのに押された（ボタンは押せないはず）なら何もしない
        val longitude = state.pickerLongitude ?: return
        _uiState.update {
            it.copy(
                isPlacePickerOpen = false,
                isSearchingPlace = true,
                placeSearchMessage = null
            )
        }
        viewModelScope.launch {
            // TODO(81-D-3-d) 住所の文字を逆に引く。誰の：場所を探す窓口〔箱〕placeSearchRepository の ／ 何をする：〔係〕findName( , ) に緯度・経度を渡す
            //   答えは Result<String?>（封筒）。ここでは失敗しても止めず、文字が引けなかった扱い（null）にしたいので、最後に .getOrNull()（Step 59-B と同じ）
            //   お手本：searchPlace() の placeSearchRepository.findPoint(name)
            val name: String? = placeSearchRepository.findName(latitude, longitude).getOrNull()
            _uiState.update {
                it.copy(
                    // 住所が引けなければ、今の欄の文字を残す。欄も空なら「地図で選んだ場所」（Claude）
                    placeName = name ?: it.placeName.ifBlank { "地図で選んだ場所" },
                    placeLatitude = latitude,
                    placeLongitude = longitude,
                    isSearchingPlace = false,
                )
            }
        }
    }

    /** Step 65：印が選ばれた（value が null なら「印なし（●）」が選ばれた） */
    fun onMarkChange(value: String?) {
        // TODO(65-B-2) 状態の箱の mark を、選ばれた value に書き換える
        //   お手本：すぐ上の onAllDayChange の中身 1 行（項目の名前だけ違う）
        _uiState.update { it.copy(mark = value) }
    }

    /**
     * 日付/時刻を選ぶダイアログを開く。
     *
     * どのダイアログを出すかは画面側が [PickerTarget] で伝えてくる。
     * ここは旗を立てるだけで、ダイアログを描くのは画面の仕事。
     */
    fun onPickerOpen(target: PickerTarget) {
        _uiState.update { it.copy(pickerTarget = target) }
    }

    /** 開いているダイアログを閉じる。選ばれた値は受け取らないので、何も変えずに旗だけ下ろす。 */
    fun onPickerDismiss() {
        _uiState.update { it.copy(pickerTarget = null) }
    }

    fun onStartDateChange(value: LocalDate) {
        _uiState.update { it.copy(startDate = value) }
    }

    fun onStartTimeChange(value: LocalTime) {
        _uiState.update { it.copy(startTime = value) }
    }

    fun onEndDateChange(value: LocalDate) {
        _uiState.update { it.copy(endDate = value) }
    }

    fun onEndTimeChange(value: LocalTime) {
        _uiState.update { it.copy(endTime = value) }
    }

    fun onDueTimeChange(value: LocalTime) {
        _uiState.update { it.copy(dueTime = value) }
    }

    fun onDueDateChange(value: LocalDate) {
        _uiState.update { it.copy(dueDate = value) }
    }

    /**
     * リマインダーの選択メニューを開く。旗を立てるだけで、メニューを描くのは画面の仕事。
     * onPickerOpen と同じ形。
     */
    fun onReminderMenuOpen() {
        _uiState.update { it.copy(isReminderMenuOpen = true) }
    }

    /** メニューを閉じる（外側を押されたとき）。何も選ばれていないので値は変えない。 */
    fun onReminderMenuDismiss() {
        _uiState.update { it.copy(isReminderMenuOpen = false) }
    }

    /**
     * リマインダーを選ぶ。null は「通知なし」。
     * 選んだら自動では閉じないので、値の変更と同時に閉じる（grammar §3-(107)）。
     */
    fun onReminderChange(value: Int?) {
        _uiState.update {
            it.copy(
                reminderMinutesBefore = value,
                isReminderMenuOpen = false,
            )
        }
    }


    /**
     * 入力された内容を 1 件保存する。
     *
     * 保存できたら [ScheduleEditUiState.isSaved] を立てる。
     * 画面はそれを見て前の画面に戻る。一覧は Flow 経由で勝手に更新されるので、
     * ここから一覧に「増えたよ」と伝える必要はない。
     */
    fun save() {

        val myUid = uid ?: return

        // TODO(33-D-1) 誰の：掲示板の、今貼ってある紙の ／ 何をする：その id を取り出す。白紙なら自分の uid（＝マイカレンダー）
        //   掲示板は selectedCalendarRepository.selected。保存の瞬間に 1 回読むだけなので collect ではなく .value（§2-(58)）
        //   形は 33-C の calendarId = calendar?.id ?: uid と同じ
        val targetCalendarId = selectedCalendarRepository.selected.value?.id ?: myUid
        val state = _uiState.value
        val original = originalItem
        if (state.isSaving) return
        if (state.title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "タイトルが入っていません") }
            return
        }
        val startTime = if (state.allDay) LocalTime.MIN else state.startTime
        val endTime = if (state.allDay) LocalTime.of(23, 59) else state.endTime

        val startAt = state.startDate.toInstant(startTime)
        val endAt = state.endDate.toInstant(endTime)

        if (state.itemType == ScheduleItemType.EVENT && !(startAt < endAt)) {
            _uiState.update { it.copy(errorMessage = "終了は開始より後にしてください") }
            return
        }
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            val now = Instant.now()

            val item = when (state.itemType) {
                ScheduleItemType.EVENT -> ScheduleItem.Event(
                    id = original?.id ?: UUID.randomUUID().toString(),
                    // TODO(33-D-2) 新規なら「どのカレンダーに置くか」＝ 掲示板のカレンダー
                    calendarId = original?.calendarId ?: targetCalendarId,
                    // TODO(33-D-2) 新規なら「誰が作ったか」＝ 自分
                    createdBy = original?.createdBy ?: myUid,
                    title = state.title,
                    description = state.description.ifBlank { null },
                    updatedAt = now,
                    startAt = startAt,
                    endAt = endAt,
                    allDay = state.allDay,
                    // TODO(65-B-4) 選んだ印を予定に入れる。お手本：すぐ上の allDay = state.allDay
                    mark = state.mark,
                    // TODO(81-D-1-d) 入力欄の場所を予定に入れる。誰の：状態（state）に ／ 何をする：〔係〕toPlace() で場所カードにしてもらう
                    //   toPlace() は ScheduleEditUiState.kt のいちばん下に Claude が書いた（文字が空なら null を返す）
                    place = state.toPlace(),
                    // TODO(82-C-4) スイッチの値を予定に入れる。お手本：上の allDay = state.allDay
                    isPrivate = state.isPrivate,
                    // Step 55-E：写しを編集しているなら印を引き継ぐ（作り直すと既定値 null になり、黙ってつながりが切れる。Claude が書いた）
                    linkedFrom = original?.linkedFrom,
                    linkedCalendarId = original?.linkedCalendarId,
                )

                ScheduleItemType.TASK -> ScheduleItem.Task(
                    id = original?.id ?: UUID.randomUUID().toString(),
                    // TODO(33-D-2) 新規なら「どのカレンダーに置くか」＝ 掲示板のカレンダー
                    calendarId = original?.calendarId ?: targetCalendarId,
                    title = state.title,
                    description = state.description.ifBlank { null },
                    // TODO(33-D-2) 新規なら「誰が作ったか」＝ 自分
                    createdBy = original?.createdBy ?: myUid,
                    updatedAt = now,
                    dueAt = state.dueDate.toInstant(state.dueTime),
                    // TODO(55-E-2) もともとの不具合の直し：完了の状態を引き継ぐ。編集前の予定（original）がタスクならその isCompleted、
                    //   そうでなければ（新規・予定からタスクへ切り替え）false
                    //   「タスクとして見られるなら」は as?（§4-(156)。53-B の this[…] as? Timestamp と同じ）。続けて ?.isCompleted ?: false
                    isCompleted = (original as? ScheduleItem.Task)?.isCompleted ?: false,
                    isPrivate = state.isPrivate,   // Step 82（Claude。82-C-4 のタスク版）
                    // TODO(55-E-3) 写しを編集しているなら印を引き継ぐ。すぐ上の Event の枝に Claude が書いた 2 行と同じ
                    linkedFrom = original?.linkedFrom,
                    linkedCalendarId = original?.linkedCalendarId,
                )
            }

            // Step 55-E：写しの編集なら、すぐには保存せず「元の予定も書き換えますか？」を聞く（答えは saveCopy で受け取る）
            // TODO(55-E-4) 聞く条件：編集前の予定（original）が写しか ＝ その linkedFrom が無しでないか（original 自体が null かもしれないので ?.）
            if (original?.linkedFrom != null) {
                pendingCopy = item
                _uiState.update { it.copy(isSaving = false, isOverwriteDialogOpen = true) }
                return@launch   // launch の { } だけを抜ける（grammar §2 の return@launch。loadTitle と同じ）
            }

            val result = if (original == null)
                scheduleRepository.addItem(item)
            else scheduleRepository.updateItem(item)

            result
                .onSuccess {
                    // 保存できてから予約する。失敗したのに予約すると、実体の無い通知が鳴る。
                    // 編集時は ExistingWorkPolicy.REPLACE で古い予約が置き換わり、
                    // 「通知なし」に変えた場合は schedule() の中で取り消される（grammar §8-(106)）。
                    // Step 83：入力欄の分数を「自分の付箋」として貼る（「なし」なら剥がす）。予定を保存できてから（付箋のルールは「予定がある」ことを確かめる）
                    // TODO(83-D-5) 誰の：〔箱〕reminderSettingRepository の ／ 何をする：〔係〕setMyReminder で、この予定（item）の id と入力欄の分数（state.reminderMinutesBefore）を渡す
                    //   ここは suspend の中（launch の中）なので、そのまま呼べる。答えの封筒は使わない（失敗しても予定の保存は済んでいる）
                    reminderSettingRepository.setMyReminder(item.id, state.reminderMinutesBefore)
                    reminderScheduler.schedule(item, state.reminderMinutesBefore)   // Step 83：何分前は入力欄から
                    // Step 55-D：元を保存できてから、写しを作る・外す（元が無いと、写しの作成はルールに断られる）
                    // Step 82：非公開の予定はほかのカレンダーへ入れない（要件定義書。Claude）
                    if (!item.isPrivate) syncLinks(item, myUid, state)
                    _uiState.update {
                        it.copy(isSaving = false, isSaved = true)
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isSaved = false,
                            errorMessage = "保存できていません"
                        )
                    }
                }
        }
    }

    /**
     * 「元の予定も書き換えますか？」に答えた（Step 55-E）。
     *
     * はい  … 元を、写しで入力した中身に書き換える（元の置き場所・作った人・元のリマインダーのまま）。写し自身も入力どおりに書く
     *          （中身は関数が書き写すものと同じ。写しのリマインダーを変えた場合のため）。ほかの写しには関数が書き写す
     * いいえ … この写しだけ入力どおりに書き換え、つながりを切る（ふつうの予定になる）
     * どちらも、ルールが「元を作った人か」を確かめる（55-B）。
     */
    fun saveCopy(overwriteOriginal: Boolean) {
        val copy = pendingCopy ?: return
        val from = copy.linkedFrom ?: return
        _uiState.update {
            it.copy(
                isOverwriteDialogOpen = false,
                isSaving = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result: Result<Unit> = if (overwriteOriginal) {
                // 元を 1 回読む（読めなければ書き換えられない）
                val original = scheduleRepository.getItem(from).getOrNull()
                if (original == null) {
                    Result.failure(IllegalStateException("元の予定が読めません"))
                } else {
                    // TODO(55-E-6) 元を書き換える：誰の：予定の窓口〔箱〕scheduleRepository の ／ 何をする：上書きする〔係〕updateItem
                    //   渡すのは「写しの入力を元に当てはめたもの」＝ copy.toOriginalOf(original)（55-E-5 で作る係）
                    //   その答え（Result）を、名前 originalResult の〔箱〕に入れる
                    val originalResult = scheduleRepository.updateItem(copy.toOriginalOf(original))
                    // 元を書けたら、写し自身も書く（Claude が書いた）
                    if (originalResult.isSuccess) scheduleRepository.updateItem(copy) else originalResult
                }
            } else {
                // TODO(55-E-7) つながりを切って写しだけ書き換える：誰の：予定の窓口の ／ 何をする：updateItem
                //   渡すのは「印を消した写し」＝ copy.withoutLink()（Claude が書いた係）
                scheduleRepository.updateItem(copy.withoutLink())
            }

            result
                .onSuccess {
                    // Step 83：写しのリマインダーも自分の付箋に貼る（83-D-5 と同じ。Claude）
                    reminderSettingRepository.setMyReminder(copy.id, _uiState.value.reminderMinutesBefore)
                    reminderScheduler.schedule(copy, _uiState.value.reminderMinutesBefore)   // 写しのリマインダー（入力どおり）を予約し直す
                    pendingCopy = null
                    _uiState.update { it.copy(isSaving = false, isSaved = true) }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = "保存できていません"
                        )
                    }
                }
        }
    }

    /** 「元の予定も書き換えますか？」で［やめる］・小窓の外が押された（編集を続ける。Claude が書いた） */
    fun dismissOverwriteDialog() {
        pendingCopy = null
        _uiState.update { it.copy(isOverwriteDialogOpen = false) }
    }

    /**
     * 「ほかのカレンダーにも入れる」のチェックどおりに、写しを作る・外す（Step 55-D）。
     * 作成画面から入れた写しにはリマインダーを付けない（元に付けたリマインダーと 2 回鳴らないため。付けたいときは詳細画面の小窓から）。
     * 写しの作成・削除に失敗しても、元の保存は済んでいるので画面は閉じる（あとで詳細画面から入れ直せる）
     */
    private suspend fun syncLinks(item: ScheduleItem, myUid: String, state: ScheduleEditUiState) {
        for (target in state.linkTargets) {
            val checked = target.calendarId in state.checkedLinkIds
            // TODO(55-D-3) 写しを作る条件：チェックが付いている（checked）「かつ」まだ入っていない（target.alreadyLinked ではない）
            if (checked && !target.alreadyLinked) {
                scheduleRepository.addItem(item.toLinkedCopy(target.calendarId, myUid))
            }
            // TODO(55-D-4) 写しを外す条件：チェックが付いていない「かつ」もう入っている（55-D-3 の逆）
            if (!checked && target.alreadyLinked) {
                val copyId = linkedCopyId(item.id, target.calendarId)
                scheduleRepository.deleteItem(copyId)
                reminderScheduler.cancel(copyId)   // 写しのリマインダーも取り消す（Step 26 の削除と同じ）
            }
        }
    }
}

/** 画面で選んだ「日付」と「時刻」を、端末のタイムゾーンで 1 つの [Instant] にする。 */
private fun LocalDate.toInstant(time: LocalTime): Instant =
    atTime(time).atZone(ZoneId.systemDefault()).toInstant()