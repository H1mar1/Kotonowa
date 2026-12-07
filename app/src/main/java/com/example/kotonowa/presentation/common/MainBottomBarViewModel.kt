package com.example.kotonowa.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.domain.model.isUnread
import com.example.kotonowa.domain.model.readKey
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.ChatReadRepository
import com.example.kotonowa.domain.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.log10

/**
 * 下のタブの頭脳（Step 52-D）。「どれか 1 つでも読んでいないトークがあるか」だけを持つ。
 *
 * トーク一覧の頭脳（ChatListViewModel）と同じ 3 本の管（グループ・DM・最後に読んだ時刻）を束ねるが、
 * 行は作らず、答えは「はい／いいえ」1 つだけ。タブはホーム・タスク・チャットの 3 画面にあるので、
 * どの画面にいても、誰かが話すと（51-E の関数が lastMessageAt を書き換えると）すぐ点が付く。
 *
 * MainBottomBar の中で hiltViewModel() で受け取る。3 画面の頭脳は触らずに済む（2026-12-08 にユーザーが選択）。
 */
@HiltViewModel
class MainBottomBarViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val chatRepository: ChatRepository,
    private val chatReadRepository: ChatReadRepository,
) : ViewModel() {

    // 状態が 1 つ（はい／いいえ）だけなので、UiState の data class は作らない（Step 25 の「変わるものだけ管にする」と同じく、必要な分だけ）
    private val _hasUnreadChat = MutableStateFlow(false)
    val hasUnreadChat: StateFlow<Boolean> = _hasUnreadChat.asStateFlow()

    init {
        observeUnread()
    }

    private fun observeUnread() {
        val uid = authRepository.currentUser?.uid ?: return   // ログインしていなければ点は出さないまま（false）

        viewModelScope.launch {
            try {
                // ChatListViewModel と同じ 3 本（grammar §4-(156) の②）
                combine(
                    chatRepository.observeMyGroupChats(uid),
                    chatRepository.observeMyDirectChats(uid),
                    chatReadRepository.observeLastReadAt(uid),
                ) { groups, directs, lastReadAt ->
                    // TODO(52-D-1) グループのトークに、1 つでも未読があるか。{ } の中は「この 1 つは未読か」の条件
                    //   誰の：この頭脳の ／ 何をする：isUnread〔係〕で、このグループの最後の発言の時刻と、表から引いた最後に読んだ時刻を比べる
                    //   お手本は ChatListViewModel の groupRows の hasUnread = isUnread(group.lastMessageAt, lastReadAt[roomId.readKey])
                    //   ただしここには val roomId が無いので、見出しは札をその場で作って ChatRoomId.Group(group.id).readKey と書く
                    //   any { } は「1 つでも条件に合うものがあるか」（grammar §4-(125)。メンバー画面の isOwner と同じ道具）
                    val groupUnread = groups.any { group ->
                        isUnread(
                            group.lastMessageAt,
                            lastReadAt[ChatRoomId.Group(group.id).readKey]
                        )
                    }

                    // TODO(52-D-2) DM 版。すぐ上の 1 行と同じ形（groups → directs、group → chat、札の〔型〕Group → Direct）
                    val directUnread = directs.any { chat ->
                        isUnread(
                            chat.lastMessageAt,
                            lastReadAt[ChatRoomId.Direct(chat.id).readKey]
                        )
                    }

                    // TODO(52-D-3) { } の答え（最後の行）：グループ「または」DM のどちらかに未読があるか
                    //   「または」は ||（左か右のどちらかが「はい」なら「はい」。grammar §4-(122)。ルールの isMember と同じ記号）
                    groupUnread || directUnread
                }.collect { hasUnread ->
                    // TODO(52-D-4) 誰の：掲示の箱〔箱〕_hasUnreadChat の ／ 何をする：中身（.value）を、流れてきた hasUnread に書き換える
                    //   Step 33-A の掲示板の .value = … と同じ形（右に書くのは中身。箱そのものではない）
                    _hasUnreadChat.value = hasUnread
                }
            } catch (e: CancellationException) {
                throw e   // 取り止めの合図は失敗ではない（grammar §2-(91)。Exception より上に置く）
            } catch (e: Exception) {
                // 読めなくても点が出ないだけで、画面は困らない（ログアウトの瞬間の PERMISSION_DENIED もここに来る）。だから何もしない
            }
        }
    }
}
