package com.example.kotonowa.presentation.calendar.detail

import com.example.kotonowa.domain.model.ChatRoomId
import com.example.kotonowa.presentation.calendar.LinkTarget
import java.time.Instant
import com.example.kotonowa.domain.model.ScheduleItem

/**
 * 予定/タスクの詳細画面の「今の状態」をまとめたもの。
 *
 * 画面（Composable）はこの箱だけを見て描き、
 * 中身を書き換えるのは ScheduleDetailViewModel の仕事。
 *
 * 開いた瞬間に getItem で 1 件読み込むので isLoading は true 始まり
 * （CalendarUiState は false 始まりだったのと逆）。
 * 削除は ScheduleEditUiState の isSaving / isSaved と同じ形で
 * isDeleting / isDeleted を使う。
 */
data class ScheduleDetailUiState(

    val item: ScheduleItem? = null,

    val isLoading: Boolean = true,

    val isDeleting: Boolean = false,

    val isDeleted: Boolean = false,

    val errorMessage: String? = null,

    /**
     * この予定・タスクを書き換えてよいか（Step 38）。「いいえ」なら［編集］［削除］を出さない。
     * ホーム（CalendarUiState）と違い、最初は「いいえ」。開いた瞬間はまだ予定も肩書きも分かっていないため、
     * 分かってから出す（閲覧者の画面に一瞬だけ［削除］が出るのを防ぐ）。
     */
    // TODO(38-C-1) 型は「はい／いいえ」、最初は「いいえ」
    val canEdit: Boolean = false,

    /**
     * Step 55-E：写しなら、元を作ったのが自分か（Claude が書いた）。写しを編集できるのは元を作った人だけ（要件定義書「つながった予定」）。
     * 元を 1 回読んで分かる。元が読めない（元のカレンダーのメンバーでない）ときは「いいえ」のまま
     */
    val isOriginalCreator: Boolean = false,

    // Step 53-G：［トークに貼る］の「貼る先を選ぶ」小窓（Claude が書いた）。開く・閉じる・読み込み中・並べるトーク
    val isPasteDialogOpen: Boolean = false,
    val isPasteLoading: Boolean = false,
    val pasteTargets: List<PasteTarget> = emptyList(),

    // Step 55-C：［ほかのカレンダーにも追加］の小窓（Claude が書いた）。開く・閉じる・読み込み中・入れ先の候補・結果の一言
    val isCopyDialogOpen: Boolean = false,
    val isCopyLoading: Boolean = false,
    val copyTargets: List<LinkTarget> = emptyList(),
    val copyMessage: String? = null,
    // TODO(55-C-1) 写しのリマインダー（何分前か、または「なし」）。最初は「なし」
    //   作成画面の ScheduleEditUiState の reminderMinutesBefore と同じ〔型〕・同じ既定値
    val copyReminder: Int? = null,
    /** Step 83：この予定の、自分のリマインダー（何分前）。null は通知なし。83-E で見張って入れる */
    val myReminder: Int? = null,

    // Step 72：題名の下に出す、この予定のカレンダーの名前と色（Claude が書いた）。
    // マイカレンダーは名前「マイカレンダー」・色 null（画面がテーマの主役の色で塗る）
    val calendarName: String? = null,
    val calendarColor: String? = null,
)


/**
 * ［トークに貼る］の貼る先 1 つ（Step 53-G。Claude が書いた）。トーク一覧の行（ChatListRow）を小さくしたもの。
 *
 * @property roomId どのトークか（グループか DM か。NavHost が行き先を決めるのに使う）
 * @property title 名前（グループならカレンダー名、DM なら相手の名前）
 * @property lastMessageAt 最後の発言の時刻（トーク一覧と同じく新しい順に並べるため）
 */
data class PasteTarget(
    val roomId: ChatRoomId,
    val title: String,
    val lastMessageAt: Instant?,
)
