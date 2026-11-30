package com.example.kotonowa.presentation.chat.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.domain.repository.AuthRepository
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

/**
 * トーク一覧の頭脳（Step 49-E → 51-H）。
 *
 * グループのトーク（observeMyGroupChats。51-H-A）と DM（observeMyDirectChats。51-C）の 2 本の管を
 * combine で 1 本に束ね（grammar §2-(143)）、同じ形の行（[ChatListRow]）にそろえてから、最後の発言の新しい順に並べる。
 * どちらかに新しい発言が来る（51-E の関数が lastMessageAt を書き換える）たびに、並びが作り直されて流れてくる。
 */
@HiltViewModel
class ChatListViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    // TODO(51-H-7) チャットの窓口。49-E のころはカレンダーの窓口（calendarRepository）を見ていたが、
    //   グループも DM もチャットの窓口から読むようになった（51-H-A）。上の 1 行と同じ形。名前は chatRepository、〔型〕は ChatRepository
    private val chatRepository: ChatRepository,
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
                ) { groups, directs ->
                    // groups ＝ 1 本目から来た List<GroupChat> ／ directs ＝ 2 本目から来た List<DirectChat>（名前は { } の左で付けた）

                    // グループのトークを、行の形にそろえる（Claude が書いた。下の DM の行のお手本）
                    val groupRows = groups.map { group ->
                        ChatListRow(
                            roomId = ChatRoomId.Group(group.id),
                            title = group.name,
                            color = group.color,
                            lastMessageText = group.lastMessageText,
                            lastMessageAt = group.lastMessageAt,
                        )
                    }

                    // DM を、行の形にそろえる。すぐ上の groupRows と同じ形
                    val directRows = directs.map { chat ->
                        ChatListRow(
                            // TODO(51-H-9) 押したら開くトークの札。DM の札〔型〕Direct に、この部屋の id〔箱〕を入れて作る
                            //   上の ChatRoomId.Group(group.id) と同じ作り方（51-F-6 の札づくりとも同じ）
                            roomId = ChatRoomId.Direct(chat.id),
                            // TODO(51-H-9) 行の名前。DM では相手の名前（DirectChat の箱の名前は 51-A で付けた otherName）
                            title = chat.otherName,
                            color = null, // DM は色を持たない（画面は人の絵文字を出す）
                            lastMessageText = chat.lastMessageText,
                            lastMessageAt = chat.lastMessageAt,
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
}
