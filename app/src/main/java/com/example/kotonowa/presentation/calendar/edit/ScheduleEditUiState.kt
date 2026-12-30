package com.example.kotonowa.presentation.calendar.edit

import com.example.kotonowa.domain.model.Place
import com.example.kotonowa.presentation.calendar.LinkTarget
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * 作成画面で「予定」と「タスク」のどちらを作ろうとしているか。
 *
 * 画面上部の切り替えボタンで選ぶ。保存するときに
 * `ScheduleItem.Event` と `ScheduleItem.Task` のどちらを組み立てるかがこれで決まる。
 */
enum class ScheduleItemType {
    EVENT,
    TASK,
}

/**
 * 日付/時刻を選ぶダイアログのうち、いまどれを開いているか。
 *
 * 4 つの入力欄（開始・終了 × 日付・時刻）でダイアログを使い回すため、
 * 「開いている / 閉じている」ではなく「どれを開いているか」で持つ。
 * どれも開いていないときは null。
 */
enum class PickerTarget {
    START_DATE,
    START_TIME,
    END_DATE,
    END_TIME,
    DUE_DATE,
    DUE_TIME,
}

/**
 * 予定/タスクの作成画面の「今の状態」をまとめて表したもの。
 *
 * 画面（Composable）はこの箱だけを見て描き、
 * 中身を書き換えるのは ScheduleEditViewModel の仕事。
 * 入力中の値もここに持つので、画面が作り直されても入力が消えない。
 */
data class ScheduleEditUiState(

    /** 予定とタスクのどちらを作ろうとしているか。画面上部の切り替えで変わる。 */
    val itemType: ScheduleItemType = ScheduleItemType.EVENT,

    val title: String = "",
    val description: String = "",
    val allDay: Boolean = false,

    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,

    val startDate: LocalDate = LocalDate.now(),
    val startTime: LocalTime = LocalTime.now().truncatedTo(ChronoUnit.HOURS).plusHours(1),
    val endDate: LocalDate = startDate,
    val endTime: LocalTime = startTime.plusHours(1),
    val dueDate: LocalDate = LocalDate.now(),
    val dueTime: LocalTime = LocalTime.of(23, 59),

    /**
     * 何分前に通知するか。null は「通知なし」。
     * ScheduleItem.reminderMinutesBefore にそのまま入る（Step 13 で用意した受け皿）。
     */
    // ★1 「数値、または通知なし」を表す型（§4-⑯）。既定は通知なし
    val reminderMinutesBefore: Int? = null,

    // Step 65：升目に出す印（絵文字 1 つ）。null ＝ 選んでいない（「●」）。予定だけで使う
    // TODO(65-B-1) 印の箱。名前は mark、中身は「文字、または無し」、既定値は null
    //   お手本：すぐ上の reminderMinutesBefore の 1 行（型だけ String? に）
    val mark: String? = null,

    // Step 81：場所（予定だけ）。入力欄の文字と、地図上の点（緯度・経度）を別々に持つ
    //   placeName      … 入力欄の文字。空なら「場所なし」として保存する（description の "" と同じ考え方）
    //   placeLatitude  … 点の緯度。🔍（81-D-2）や地図（81-D-3）で決まる。まだ無ければ null（Claude）
    //   placeLongitude … 点の経度（同上。Claude）
    // TODO(81-D-1-a) 場所の文字の箱。名前は placeName、中身は文字、既定値は空の文字
    //   お手本：上の val description: String = "",
    val placeName: String = "",
    val placeLatitude: Double? = null,
    val placeLongitude: Double? = null,
    // Step 81-D-2：🔍 で点を探しているところか（探している間は 🔍 を押せなくする。二度押し防止。Step 17 の isSaving と同じ考え方）
    // TODO(81-D-2-b) 探しているかの箱。名前は isSearchingPlace、はい／いいえ、既定値は「いいえ」
    //   お手本：上の val isSaving: Boolean = false,
    val isSearchingPlace: Boolean = false,
    // 探した結果の一言（「見つかりませんでした」など）。null ＝ 何も出さない（Claude）
    val placeSearchMessage: String? = null,
    // Step 81-D-3：「地図で選ぶ」の小窓が開いているか（リマインダーのメニューの isReminderMenuOpen と同じ考え方）
    // TODO(81-D-3-a) 開いているかの箱。名前は isPlacePickerOpen、はい／いいえ、既定値は「いいえ」
    //   お手本：下の val isReminderMenuOpen: Boolean = false,
    val isPlacePickerOpen: Boolean = false,
    // 小窓の中で今立っているピン。［この場所にする］を押すまでは placeLatitude / placeLongitude（決まった点）とは別に持つ（Claude）。
    //   別にしておくと、× で閉じたとき「決まった点」がそのまま残る
    val pickerLatitude: Double? = null,
    val pickerLongitude: Double? = null,

    /**
     * リマインダーの選択メニューが開いているか。
     * ピッカーの開閉を pickerTarget で持っているのと同じ考え方（grammar §3-(107)）。
     */
    // ★2 開いている / 閉じている の 2 択。既定は閉じている
    val isReminderMenuOpen: Boolean = false,

    /** 開いているピッカー。null ならどれも開いていない。 */
    val pickerTarget: PickerTarget? = null,

    /**
     * Step 55-D：「ほかのカレンダーにも入れる」の候補（Claude が書いた）。
     * 作成するときと、ふつうの予定（写しではない）を編集するときだけ並ぶ。写しの編集（55-E）では空のまま
     */
    val linkTargets: List<LinkTarget> = emptyList(),

    /**
     * Step 55-D：チェックが付いているカレンダーの id の集まり。保存したとき、ここにあって写しがまだ無いものに写しを作り、
     * ここに無くて写しがあるものから写しを外す。
     */
    // TODO(55-D-1) 〔型〕は「文字の集まり（同じものは 1 つだけ）」、最初は空の集まり
    //   升目の datesWithItems（Step 23）と同じ「Set」。中身が LocalDate ではなく文字（カレンダーの id）
    val checkedLinkIds: Set<String> = emptySet(),

    /** Step 55-E：つながった写しを編集しているか（画面に一言出す。Claude が書いた） */
    val isEditingCopy: Boolean = false,

    /** Step 55-E：「元の予定も書き換えますか？」の小窓を開いているか（Claude が書いた） */
    val isOverwriteDialogOpen: Boolean = false,

    /** Step 72：編集で開いたか（上のバーの題名を「予定を編集」にする。作成なら「新しい予定」。Claude が書いた） */
    val isEditMode: Boolean = false,

    // Step 82：非公開にするか（スイッチの今の値）
    // TODO(82-C-1) 名前は isPrivate、中身は「はい／いいえ」、最初は「いいえ」（公開）
    //   お手本：上の val allDay: Boolean = false,
    val isPrivate: Boolean = false,

    /**
     * Step 82：非公開のスイッチを出すか（Claude が書いた）。共有カレンダーで、作った本人のときだけ true。
     * マイカレンダーはもともと本人だけ／ほかの人が作った予定は本人しか切り替えられない（ルール）／写しは元に合わせるので出さない
     */
    val canBePrivate: Boolean = false,

    )

/**
 * Step 81：入力欄の場所を、予定に入れる場所カード（Place）にする（Claude が書いた）。save() から呼ぶ。
 * 文字が空（空白だけも）なら「場所なし」（null）。点は入力欄とは別の箱から、そのまま持っていく。
 */
fun ScheduleEditUiState.toPlace(): Place? =
    if (placeName.isBlank()) null
    else Place(name = placeName.trim(), latitude = placeLatitude, longitude = placeLongitude)
