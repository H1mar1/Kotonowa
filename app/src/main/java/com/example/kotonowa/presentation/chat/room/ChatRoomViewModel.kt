package com.example.kotonowa.presentation.chat.room

import com.example.kotonowa.domain.model.ChatProfile
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.CalendarRepository
import com.example.kotonowa.domain.model.ChatAttachment
import com.example.kotonowa.domain.model.ChatMessage
import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.domain.model.readKey
import com.example.kotonowa.domain.model.toChatAttachment
import com.example.kotonowa.domain.repository.ScheduleRepository
import com.example.kotonowa.domain.repository.ChatReadRepository
import com.example.kotonowa.domain.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** 📎 の一覧に並べる範囲（今日から何日先まで。Step 53-F で Claude が決めた） */
private const val PICKER_DAYS = 60L

/** 1 回の発言の長さの上限。ルール（firestore.rules の text.size() <= 1000）と同じ数にする */
private const val MAX_MESSAGE_LENGTH = 1000

/**
 * トーク画面の頭脳（Step 49-D）。① ではグループ（共有カレンダーごと）のトークだけ。
 *
 * 住所 "chat_room/{calendarId}"（グループ）か "dm_room/{chatId}"（DM。Step 51-F）の id を SavedStateHandle から受け取る。
 * 開いた瞬間に ① カレンダー名を 1 回読み ② 発言を見張り始める。
 * 送ったあとに一覧を読み直す処理は書かない（見張りが新しい発言を流してくる。Step 17-F と同じ）。
 */
@HiltViewModel
class ChatRoomViewModel @Inject constructor(
    authRepository: AuthRepository,
    private val calendarRepository: CalendarRepository,
    private val chatRepository: ChatRepository,
    // TODO(52-B-1) 未読の窓口（52-A）。すぐ上の 1 行と同じ形。名前は chatReadRepository、〔型〕は ChatReadRepository
    private val chatReadRepository: ChatReadRepository,
    // TODO(53-F-2) 予定の窓口（Step 14）。📎 の一覧で、カレンダーごとに予定を読むのに使う
    //   すぐ上の 1 行と同じ形。名前は scheduleRepository、〔型〕は scheduleRepository
    private val scheduleRepository: ScheduleRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    // 自分の uid（「自分の発言か」の判定と、DM の相手を決めるのに使う）
    private val myUid: String? = authRepository.currentUser?.uid

    // 窓口に渡す「どのトークか」の札（Step 51-B / 5-F）。
    // この画面は 2 つの住所から開かれる：グループ "chat_room/{calendarId}" ／ DM "dm_room/{chatId}"。
    // どちらの穴に値が入っているかで、グループか DM かを見分ける（入っていない方は null）
    private val roomId: ChatRoomId = run {
        val calendarId: String? = savedStateHandle["calendarId"]
        val chatId: String? = savedStateHandle["chatId"]
        // TODO(51-F-6) 条件だけの when（grammar §5-(64)。ScheduleDetailContent と同じ形）で札を作る
        //   calendarId が無しでない → グループの札（51-B-4 と同じ作り方）
        //   chatId が無しでない     → DM の札（作り方は同じ。子の名前と中身だけ違う）
        //   どちらも無い           → navigate の書き間違い＝バグなので落とす（else -> error("…")。Step 18-B の checkNotNull と同じ考え方）
        when {
            calendarId != null -> ChatRoomId.Group(calendarId)
            chatId != null -> ChatRoomId.Direct(chatId)
            else -> error("calendarId も chatId もありません")
        }
    }

    // Step 53-G：詳細画面の［トークに貼る］から開かれたときだけ、貼る予定の id が入っている（住所の ?attach=…。無ければ null）
    private val attachItemId: String? = savedStateHandle["attachItemId"]

    // 自分の uid は最初に 1 回入れておく（画面が「自分の発言か」を判定するため）
    private val _uiState =
        MutableStateFlow(ChatRoomUiState(myUid = myUid))
    val uiState: StateFlow<ChatRoomUiState> = _uiState.asStateFlow()

    init {
        loadTitle()
        observeMessages()
        observeProfiles()
        // TODO(53-G-4) 貼る予定の id があれば（null でなければ）、その予定を読んで札に置く（下の loadAttachment を、その id で呼ぶ）
        //   Step 19-C の編集画面と同じ形：if (itemId != null) load(itemId)（if の中では ? が外れた String として渡せる）
        if (attachItemId != null) loadAttachment(attachItemId)
    }

    /**
     * 詳細画面の［トークに貼る］から来たとき、その予定を 1 回読んで、写しを札に置く（Step 53-G）。
     * 1 回きりで読む（getItem。編集画面の load と同じ側）。読めなければ札を出さないだけ（話すのには困らない）
     */
    private fun loadAttachment(itemId: String) {
        viewModelScope.launch {
            // TODO(53-G-5) 誰の：予定の窓口〔箱〕scheduleRepository の ／ 何をする：この予定（itemId）を 1 回読む〔係〕getItem
            //   読めたら（.onSuccess { item -> … }）、写しにして（item.toChatAttachment()。53-F-6）札に置く（setAttachment〔係〕。53-E）
            //   形は loadTitle の calendarRepository.getCalendar(…).onSuccess { calendar -> … } と同じ。{ } の中は setAttachment(…) の 1 行
            scheduleRepository.getItem(itemId)
                .onSuccess { item -> setAttachment(item.toChatAttachment()) }
        }
    }

    /**
     * Step 60：発言の横に出す「今の名前とアイコン」を集める。
     * グループは名簿を見張る（誰かが名前を変えたら、関数が名簿の行を書き換え、ここに流れてくる）。
     * DM は部屋を 1 回読む（相手は 1 人だけで、開いている間に変わることは少ないため。loadTitle と同じ考え方）。
     * 読めなくても話はできるので、失敗は画面に出さない
     */
    private fun observeProfiles() {
        viewModelScope.launch {
            when (roomId) {
                is ChatRoomId.Group -> runCatching {
                    calendarRepository.observeMembers(roomId.calendarId).collect { members ->
                        // 名簿の並びを「uid → プロフィール」の表にする（grammar §4-(173) の associate）
                        val profiles = members.associate { member ->
                            // TODO(60-C-1) 「この人の uid」to「この人の ChatProfile」の組を作る
                            //   名前は メンバー画面と同じ並び（member.displayName ?: member.email ?: "（名前未登録）"。34-C の MemberItem.name と同じ）
                            //   アイコンの 3 つは member.photoUrl / member.iconEmoji / member.iconColor（60-A-1 で足した名前）
                            member.uid to ChatProfile(
                                name = member.displayName ?: member.email ?: "（名前未登録）",
                                photoUrl = member.photoUrl,
                                iconEmoji = member.iconEmoji,
                                iconColor = member.iconColor,
                            )
                        }
                        _uiState.update { it.copy(profiles = profiles) }
                    }
                }

                is ChatRoomId.Direct -> {
                    val uid = myUid ?: return@launch
                    val chat = chatRepository.getDirectChat(roomId.chatId, uid).getOrNull() ?: return@launch
                    // DM の相手 1 人分だけの表（自分の発言には名前もアイコンも出さないので、自分の分は要らない。Claude が書いた）
                    val profile = ChatProfile(
                        name = chat.otherName,
                        photoUrl = chat.otherPhotoUrl,
                        iconEmoji = chat.otherIconEmoji,
                        iconColor = chat.otherIconColor,
                    )
                    _uiState.update { it.copy(profiles = mapOf(chat.otherUid to profile)) }
                }
            }
        }
    }

    /**
     * 上のバーに出す名前を 1 回読む（名前は開いている間は変わらないので見張らない。Step 25 と同じ考え方）。
     * グループならカレンダー名、DM なら相手の名前（Step 51-F）。名前が読めなくても話はできるので、失敗は画面に出さない
     */
    private fun loadTitle() {
        viewModelScope.launch {
            // 札の種類で読み先を変える（51-B の messagesOf と同じ when。枝の中では roomId をその種類として扱える）
            when (roomId) {
                is ChatRoomId.Group ->
                    calendarRepository.getCalendar(roomId.calendarId)
                        .onSuccess { calendar ->
                            _uiState.update { it.copy(title = calendar?.name ?: "") }
                        }

                is ChatRoomId.Direct -> {
                    val uid = myUid ?: return@launch
                    // TODO(51-F-7) 誰の：チャットの窓口の ／ 何をする：この DM の部屋（roomId の chatId）を、自分の uid で 1 回読む
                    //   すぐ上のグループの枝の getCalendar の行と同じ形
                    chatRepository.getDirectChat(roomId.chatId, uid)
                        // TODO(51-F-8) 読めたら、題名を相手の名前（chat の otherName）にする。部屋が無ければ ""
                        //   すぐ上のグループの枝の onSuccess と同じ形（calendar → chat、name → otherName）
                        .onSuccess { chat ->
                            _uiState.update { it.copy(title = chat?.otherName ?: "") }
                        }
                }
            }
        }
    }

    /** 発言を見張る。誰かが送るたびに、増えた並びが流れてくる */
    /**
     * このトークを「今、読んだ」と名刺に記録する（Step 52-B）。
     * 失敗しても画面には出さない（読んだ印が付かないだけで、話すのには困らない。次に発言が来たらまた書く）。
     * Step 28 の saveUser と同じく「何度呼んでも同じ結果」なので、エラー処理を省ける。
     */
    private fun markAsRead() {
        val uid = myUid ?: return
        viewModelScope.launch {
            // TODO(52-B-3) 誰の：未読の窓口〔箱〕chatReadRepository の ／ 何をする：自分（uid）が、このトークを読んだと記録する〔係〕markRead
            //   渡す 2 つ：自分の uid〔箱〕と、この札の見出し roomId.readKey（52-A-1 の拡張プロパティ。( ) は付けない）
            //   お手本は loadTitle の chatRepository.getDirectChat(roomId.chatId, uid)（窓口と〔係〕と渡すものが違う）
            chatReadRepository.markRead(uid, roomId.readKey)
        }
    }

    private fun observeMessages() {
        viewModelScope.launch {
            try {
                // TODO(51-B-5) 窓口の 3 つの係に渡すものを、calendarId から 51-B-4 の札に変える（この行・send・confirmDelete の 3 か所）
                chatRepository.observeMessages(roomId).collect { messages ->
                    // TODO(49-D-3) 誰の：状態の箱を ／ 何をする：messages を流れてきた messages に、isLoading を false に書き換える
                    //   TaskListViewModel の collect の中の 1 行と同じ形（名前が rows → messages に変わるだけ）
                    _uiState.update { it.copy(messages = messages, isLoading = false) }
                    // Step 52-B：画面を開いた瞬間と、開いている間に発言が増えるたびに「ここまで読んだ」を書く
                    // TODO(52-B-2) 誰の：この頭脳の ／ 何をする：下で作った「読んだと記録する」〔係〕markAsRead を呼ぶ（( ) の中は空）
                    markAsRead()
                }
            } catch (e: CancellationException) {
                throw e   // 取り止めの合図は失敗ではない（grammar §2-(91)。Exception より上に置く）
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "読み込めませんでした"
                    )
                }
            }
        }
    }

    /** 入力欄の文字が変わった */
    fun onInputChange(text: String) {
        // TODO(49-D-4) 誰の：状態の箱を ／ 何をする：input を引数の text に書き換える（TaskListViewModel の onFilterChange と同じ形）
        _uiState.update { it.copy(input = text) }
    }

    /**
     * 次の発言に貼る予定を置く（Step 53-E。Claude が書いた）。
     * 呼ぶのは 53-F（📎 の一覧で選んだ）と 53-G（詳細画面の［トークに貼る］から開いた）。置くだけで、送るのは［送信］
     */
    fun setAttachment(attachment: ChatAttachment) {
        _uiState.update { it.copy(pendingAttachment = attachment) }
    }

    /**
     * 📎 が押された（Step 53-F）。一覧を開いて、貼れる予定を 1 回だけ読む。
     *
     * 見張らずに 1 回きりにするのは、選ぶ間の短い時間しか開かないため（Step 20 の「1 回きり／購読」の使い分け。
     * 編集画面の getItem と同じ側）。見張る管（Flow）から最初の 1 回だけもらう道具が first()（grammar §2-(158)）。
     *
     * 貼れるカレンダー（要件定義書 §3.6）：
     *  グループ … そのカレンダー ＋ マイカレンダー
     *  DM      … 2 人とも入っている共有カレンダー ＋ マイカレンダー
     */
    fun openPicker() {
        val uid = myUid ?: return
        _uiState.update {
            it.copy(
                isPickerOpen = true,
                isPickerLoading = true,
                pickerCandidates = emptyList()
            )
        }

        viewModelScope.launch {
            try {
                // 自分が入っている共有カレンダー（マイカレンダーは書類が無いのでここには来ない。Step 33）
                val myCalendars = calendarRepository.observeMyCalendars(uid).first()

                // そのうち、このトークに貼ってよい共有カレンダー
                val sharedCalendars = when (roomId) {
                    // TODO(53-F-3) グループ：このトークのカレンダーだけ。{ } の中は「この 1 つを残すか」の条件
                    //   誰の：このカレンダー〔箱〕calendar の ／ id が、札の calendarId（roomId.calendarId）と同じか（==）
                    //   filter { } は条件に合うものだけ残す（grammar §4-(95)。升目の dayItems と同じ道具）
                    is ChatRoomId.Group -> myCalendars.filter { calendar -> calendar.id == roomId.calendarId }

                    is ChatRoomId.Direct -> {
                        // 相手の uid は DM の部屋から（loadTitle と同じ 1 回読み）。読めなければ共有カレンダーは無し扱い
                        val otherUid =
                            chatRepository.getDirectChat(roomId.chatId, uid).getOrNull()?.otherUid
                        myCalendars.filter { calendar ->
                            // そのカレンダーの名簿を 1 回読む（自分はメンバーなので読める。Step 34-E のルール）
                            //   読めなかったら「相手はいない」扱い（その 1 つを出さないだけで、ほかは出す）
                            val members = runCatching {
                                calendarRepository.observeMembers(calendar.id).first()
                            }
                                .getOrDefault(emptyList())
                            // TODO(53-F-4) 相手もこの名簿にいるか。{ } の中は「この 1 行は相手か」の条件
                            //   誰の：名簿の行〔箱〕member の ／ uid が、相手の uid（otherUid）と同じか
                            //   any { } は「1 つでも条件に合うものがあるか」（grammar §4-(125)。52-D の groups.any { } と同じ道具）
                            members.any { member -> member.uid == otherUid }
                        }
                    }
                }

                // 読みに行くカレンダー：共有（名前つき）＋ マイカレンダー（id ＝ 自分の uid。Step 33）
                val sources =
                    sharedCalendars.map { calendar -> calendar.id to calendar.name } + (uid to "マイカレンダー")

                // 今日の 0 時から PICKER_DAYS 日先まで（observeItems は「from 以上・to 未満」。Step 23 の observeMonth と同じ係）
                val zone = ZoneId.systemDefault()
                val from = LocalDate.now().atStartOfDay(zone).toInstant()
                val to = from.plus(PICKER_DAYS, ChronoUnit.DAYS)

                val candidates = sources.flatMap { (calendarId, calendarName) ->
                    // 1 つのカレンダーが読めなくても、ほかの分は出す（Step 30 の runCatching と同じ考え方）
                    val items = runCatching {
                        scheduleRepository.observeItems(calendarId, from, to).first()
                    }
                        .getOrDefault(emptyList())
                    items
                        .filterNot { item -> item is ScheduleItem.Task && item.isCompleted }   // 終わったタスクは貼らない
                        // TODO(82-D-5) Step 82：非公開の予定も貼らない（並びから外す）。すぐ上の 1 行と同じ filterNot（§4-(95) の filter の逆）
                        //   { } の中：その予定（item）が非公開か
                        .filterNot { item -> item.isPrivate }
                        .map { item -> AttachCandidate(item.toChatAttachment(), calendarName) }
                }
                    // TODO(53-F-5) 近い順（at の小さい順）に並べる。これが candidates に入る
                    //   お手本は §4-(125) の sortedBy { }。誰の：この行〔箱〕candidate の写し（attachment）の at で並べる
                    .sortedBy { candidate -> candidate.attachment.at }

                _uiState.update { it.copy(isPickerLoading = false, pickerCandidates = candidates) }
            } catch (e: CancellationException) {
                throw e   // 取り止めの合図は失敗ではない（grammar §2-(91)）
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isPickerLoading = false,
                        errorMessage = "予定を読み込めませんでした"
                    )
                }
            }
        }
    }

    /** 📎 の一覧の外・「閉じる」が押された（Step 53-F。Claude が書いた） */
    fun closePicker() {
        _uiState.update { it.copy(isPickerOpen = false) }
    }

    /** 📎 の一覧で 1 つ選ばれた（Step 53-F） */
    fun pickAttachment(attachment: ChatAttachment) {
        // TODO(53-F-7) 誰の：状態の箱を ／ 何をする：札（pendingAttachment）に選ばれた attachment を置き、一覧を閉じる（isPickerOpen を false）
        //   1 つの copy の中に「項目名 = 値」を 2 つ、, で区切って書く（53-E-5 と同じ）
        _uiState.update { it.copy(pendingAttachment = attachment, isPickerOpen = false) }
    }

    /** 入力欄の上の札の ✕ が押された（Step 53-E） */
    fun clearAttachment() {
        // TODO(53-E-2) 誰の：状態の箱を ／ 何をする：pendingAttachment を無し（null）に戻す
        //   すぐ上の setAttachment と同じ形（入れる値だけ違う）。dismissDelete とも同じ形
        _uiState.update { it.copy(pendingAttachment = null) }
    }

    /** 送信ボタンが押された */
    fun send() {
        val state = _uiState.value
        // 前後の空白・改行を取り除いた本文（空白だけの発言を送らせない）
        val text = state.input.trim()
        // 貼る予定（Step 53-E）。送っている間に札が変わっても、押した瞬間のものを送るよう手元に写す（state と同じ理由）
        val attachment = state.pendingAttachment

        // TODO(49-D-5) 門番 2 つ：本文が空（isEmpty()）か、送っている途中（state.isSending）なら、何もせず帰る（return）
        //   「または」は ||。ScheduleEditViewModel.save() の二度押し防止と同じ考え方
        // TODO(53-E-3) 門番を書き換える：予定を貼っていれば、本文が空でも送れる（53-C のルールの「size > 0 || 添付あり」と同じ考え）
        //   帰るのは「本文が空 かつ 貼る予定も無い（attachment == null）」か「送っている途中」のとき
        //   「かつ」は &&。&& は || より先に計算される（grammar §4-(81)）が、読みやすいように ( ) で包むとよい
        if ((text == "" && attachment == null) || state.isSending) return

        // 長すぎる発言は、ルールに断られる前にここで止める（Claude が書いた）
        if (text.length > MAX_MESSAGE_LENGTH) {
            _uiState.update { it.copy(errorMessage = "${MAX_MESSAGE_LENGTH}文字までです") }
            return
        }

        _uiState.update { it.copy(isSending = true, errorMessage = null) }

        viewModelScope.launch {
            // TODO(49-D-6) 誰の：チャットの窓口（chatRepository）の ／ 何をする：このカレンダー（calendarId）に、本文 text を送る
            // TODO(53-E-4) 3 つ目に、貼る予定（attachment〔箱〕）も渡す（53-A で約束に足した 3 つ目の引数。null なら貼らない発言になる）
            chatRepository.sendMessage(roomId, text, attachment)
                // 送れたら入力欄を空にする（送ったのに文字が残っていると、もう一度送ってしまう）
                // TODO(53-E-5) 札も外す：copy の中に「pendingAttachment を無し（null）に」を 1 つ足す（input = "" と同じく「項目名 = 値」。, で区切る）
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            input = "",
                            pendingAttachment = null
                        )
                    }
                }
                // 送れなかったら、打った文字は残したまま一言だけ出す（打ち直さなくてよいように）
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isSending = false,
                            errorMessage = "送れませんでした"
                        )
                    }
                }
        }
    }

    /**
     * 吹き出しが長押しされた（Step 50）。自分の発言なら「消しますか？」のダイアログを開く。
     * 画面は自分の吹き出しにしか長押しを付けないが、頭脳でも確かめる（ルールが最後の砦なのは変わらない）。
     */
    fun onMessageLongPress(message: ChatMessage) {
        // TODO(50-C-2) 門番：この発言の送った人（message.senderUid）が、自分（_uiState.value.myUid）と違うなら、何もせず帰る
        //   49-D-7 の「==」の逆で「!=」。49-D-5 の門番と同じく if (…) return の 1 行
        if (message.senderUid != _uiState.value.myUid) return

        // TODO(50-C-3) 誰の：状態の箱を ／ 何をする：deleteTarget を引数の message に書き換える（onInputChange と同じ形）
        _uiState.update { it.copy(deleteTarget = message) }
    }

    /** ダイアログの［やめる］か、ダイアログの外が押された */
    fun dismissDelete() {
        // TODO(50-C-4) 誰の：状態の箱を ／ 何をする：deleteTarget を無し（null）に戻す（50-C-3 と同じ形。入れる値だけ違う）
        _uiState.update { it.copy(deleteTarget = null) }
    }

    /** ダイアログの［消す］が押された（Claude が骨組みを書いた。send() と同じ形） */
    fun confirmDelete() {
        val state = _uiState.value
        // 確認中の発言が無い・消している途中なら何もしない
        val target = state.deleteTarget ?: return
        if (state.isDeleting) return

        _uiState.update { it.copy(isDeleting = true, errorMessage = null) }

        viewModelScope.launch {
            // TODO(50-C-5) 誰の：チャットの窓口（chatRepository）の ／ 何をする：このカレンダー（calendarId）から、確認中の発言（target）の id の発言を消す
            //   send() の 49-D-6 と同じ形。2 つ目の引数は発言そのものではなく、その id
            chatRepository.deleteMessage(roomId, target.id)
                // 消えた吹き出しは見張りから自然に消える（Step 18 と同じ）。ダイアログを閉じるだけ
                .onSuccess { _uiState.update { it.copy(isDeleting = false, deleteTarget = null) } }
                .onFailure {
                    _uiState.update {
                        it.copy(
                            isDeleting = false,
                            deleteTarget = null,
                            errorMessage = "消せませんでした"
                        )
                    }
                }
        }
    }
}
