package com.example.kotonowa.presentation.chat.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.domain.model.readKey
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.ChatReadRepository
import com.example.kotonowa.domain.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.round

/**
 * トーク一覧の頭脳（Step 49-E → 51-H）。
 *
 * グループのトーク（observeMyGroupChats。51-H-A）と DM（observeMyDirectChats。51-C）の 2 本の管を
 * combine で 1 本に束ね（grammar §2-(143)）、同じ形の行（[ChatListRow]）にそろえてから、最後の発言の新しい順に並べる。
 * どちらかに新しい発言が来る（51-E の関数が lastMessageAt を書き換える）たびに、並びが作り直されて流れてくる。
 *
 * Step 52-C：3 本目の管として「最後に読んだ時刻」の表（名刺の lastReadAt。52-A）も束ね、行ごとに未読かを決める。
 * トーク画面で読む（52-B が名刺に書く）と 3 本目が流れてきて、その行の赤い点が消える。
 */
@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    // TODO(51-H-7) チャットの窓口。49-E のころはカレンダーの窓口（calendarRepository）を見ていたが、
    //   グループも DM もチャットの窓口から読むようになった（51-H-A）。上の 1 行と同じ形。名前は chatRepository、〔型〕は ChatRepository
    private val chatRepository: ChatRepository,
    // TODO(52-C-2) 未読の窓口（52-A）。52-B-1 で ChatRoomViewModel に足した 1 行と同じ（名前は chatReadRepository、〔型〕は ChatReadRepository）
    private  val chatReadRepository:ChatReadRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatListUiState())
    val uiState: StateFlow<ChatListUiState> = _uiState.asStateFlow()

    init {
        observeRooms()
    }

    /** グループと DM を見張る。話す・招待を承認する・DM を作る、のどれでも行が自動で増えたり並び変わったりする */
    private fun observeRooms() {
        val uid = authRepository.currentUser?.uid
        if (uid == null) {
            _uiState.update { it.copy(isLoading = false, errorMessage = "ログイン情報が取得できませんでした") }
            return
        }

        viewModelScope.launch {
            try {
                // 2 本の管を束ねる。どちらか 1 本が流れてきたら、もう片方の最新と組にして { } が動く（§2-(143) の②）
                combine(
                    chatRepository.observeMyGroupChats(uid),
                    // TODO(51-H-8) 2 本目の管。誰の：チャットの窓口〔箱〕の ／ 何をする：自分（uid）が入っている DM の部屋を見張る〔係〕
                    //   すぐ上の 1 本目と同じ形。〔係〕の名前だけ違う（51-C で作った係）
                    chatRepository.observeMyDirectChats(uid),
                    // TODO(52-C-3) 3 本目の管。誰の：未読の窓口〔箱〕chatReadRepository の ／ 何をする：自分（uid）の「最後に読んだ時刻」の表を見張る〔係〕observeLastReadAt
                    //   すぐ上の 2 本と同じ形（窓口〔箱〕. 〔係〕(uid)）。窓口と〔係〕を 2 つとも替える（52-B-3 で踏んだところ）
                    chatReadRepository.observeLastReadAt(uid)
                ) { groups, directs, lastReadAt ->
                    // groups ＝ 1 本目から来た List<GroupChat> ／ directs ＝ 2 本目から来た List<DirectChat>（名前は { } の左で付けた）
                    // lastReadAt ＝ 3 本目から来た Map<String, Instant>（見出し readKey → 最後に読んだ時刻。52-C で足した）

                    // グループのトークを、行の形にそろえる（Claude が書いた。下の DM の行のお手本）
                    val groupRows = groups.map { group ->
                        // 札は 2 回使う（行の roomId と、表を引く見出し readKey）ので、先に〔箱〕に入れておく（52-C で Claude が組み替えた）
                        val roomId = ChatRoomId.Group(group.id)
                        ChatListRow(
                            roomId = roomId,
                            title = group.name,
                            color = group.color,
                            lastMessageText = group.lastMessageText,
                            lastMessageAt = group.lastMessageAt,
                            // 表から、このトークの見出しで「最後に読んだ時刻」を引く（無ければ null。grammar §4-(156)）→ 下の isUnread〔係〕で比べる
                            hasUnread = isUnread(group.lastMessageAt, lastReadAt[roomId.readKey]),
                        )
                    }

                    // DM を、行の形にそろえる。すぐ上の groupRows と同じ形
                    val directRows = directs.map { chat ->
                        // TODO(52-C-5) この DM の札を〔箱〕に入れておく。51-H-9 で roomId = の右に書いた札づくりを、ここへ移す
                        //   すぐ上の groupRows の val roomId = ChatRoomId.Group(group.id) と同じ形（〔型〕が Direct、中身が chat.id）
                        val roomId = ChatRoomId.Direct(chat.id)
                        ChatListRow(
                            roomId = roomId,
                            // TODO(51-H-9) 行の名前。DM では相手の名前（DirectChat の箱の名前は 51-A で付けた otherName）
                            title = chat.otherName,
                            color = null, // DM は色を持たない（画面は人の絵文字を出す）
                            lastMessageText = chat.lastMessageText,
                            lastMessageAt = chat.lastMessageAt,
                            // TODO(52-C-5) 未読か。誰の：この頭脳の ／ 何をする：isUnread〔係〕で、この DM の最後の発言の時刻と、表から引いた最後に読んだ時刻を比べる
                            //   上の groupRows の hasUnread = … と同じ形。group〔箱〕が chat〔箱〕に変わるだけ（roomId はこの枝の〔箱〕をそのまま使う）
                            hasUnread = isUnread(chat.lastMessageAt, lastReadAt[roomId.readKey]),
                        )
                    }

                    // TODO(51-H-10) 2 つの並びを 1 つにつなげて（+）、最後の発言の新しい順に並べる。これが { } の答え（最後の行）になる
                    //   まだ誰も話していない行（lastMessageAt が null）は、いちばん古い時刻 Instant.EPOCH として扱い、下にまとめる
                    //   並べ方のお手本はタスク一覧の rows.sortedByDescending { row -> row.task.dueAt }（§4-(144)）。つなげ方は §4-(153)
                    (groupRows + directRows).sortedByDescending { row -> row.lastMessageAt ?: Instant.EPOCH }
                }.collect { rows ->
                    // TODO(51-H-11) 誰の：状態の箱〔箱〕を ／ 何をする：rows を流れてきた rows に、isLoading を false に書き換える
                    //   49-E-3 の _uiState.update { it.copy(rooms = calendars, isLoading = false) } と同じ形。左の名前と右の箱が変わる
                    _uiState.update { it.copy(rows = rows, isLoading = false) }
                }
            } catch (e: CancellationException) {
                throw e   // 取り止めの合図は失敗ではない（grammar §2-(91)。Exception より上に置く）
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "トークを読み込めませんでした") }
            }
        }
    }

    /**
     * 未読か（Step 52-C）。最後の発言の時刻と、最後に読んだ時刻を比べる。
     * 「新しい情報を作る」ので頭脳に置く（Step 23 の datesWithItems と同じ考え方）。
     *
     * @param lastMessageAt そのトークの最後の発言の時刻（まだ誰も話していなければ null）
     * @param readAt 自分がそのトークを最後に読んだ時刻（一度も開いていなければ null）
     */
    private fun isUnread(lastMessageAt: Instant?, readAt: Instant?): Boolean {
        // TODO(52-C-4) 門番 2 つと、最後の比べ方。____ に入るのは、どれも「はい／いいえ」の答え
        //   ① まだ誰も話していない（発言が無い）→ 読むものが無いので、未読ではない
        if (lastMessageAt == null) return false
        //   ② 発言はあるのに、一度も開いていない → 未読
        if (readAt == null) return true
        //   ③ 両方ある → 最後の発言が、最後に読んだ時刻より「後」なら未読
        //      時刻は数と同じく < > で比べられる（grammar §4-(144)。後の時刻ほど大きい）。答えがそのまま true / false になる
        return lastMessageAt > readAt
    }
}
