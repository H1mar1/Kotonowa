package com.example.kotonowa.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * 自分のリマインダー設定の窓口（Step 83）。
 *
 * リマインダーは「予定に 1 つ」ではなく「1 人 1 枚」。予定の下の events/{予定 id}/reminders/{uid} に
 * 「何分前」を持つ。この窓口が扱うのは、いつも**今ログインしている自分の分**だけ（他人の分は読めない・書けない）。
 *
 * 予約そのもの（WorkManager）は ReminderScheduler の仕事。この窓口は「何分前にしたいか」を覚えておく係。
 */
interface ReminderSettingRepository {

    /**
     * その予定の、自分のリマインダー（何分前）を 1 回だけ読む。編集画面を開いたときや、鳴る直前の読み直しで使う。
     * 通知なし（書類が無い）なら中身は null。
     */
    // TODO(83-A-1) 戻り値の型：封筒（Result）の中に「何分前（Int）。無ければ null」
    //   お手本：UserRepository.findUserByEmail の Result<User?>（封筒＝通信できたか、? ＝居たか。Step 28）
    suspend fun getMyReminder(itemId: String): Result<Int?>

    /**
     * その予定の、自分のリマインダーを見張る。詳細画面が使う（行を押して変えたら、すぐ表示に反映するため）。
     */
    fun observeMyReminder(itemId: String): Flow<Int?>

    /**
     * その予定の、自分のリマインダーを決める。minutesBefore が null なら「通知なし」（書類を消す）。
     */
    suspend fun setMyReminder(itemId: String, minutesBefore: Int?): Result<Unit>
}
