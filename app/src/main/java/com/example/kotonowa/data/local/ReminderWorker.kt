package com.example.kotonowa.data.local

import com.example.kotonowa.domain.repository.ReminderSettingRepository
import com.example.kotonowa.R
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import com.example.kotonowa.domain.model.ScheduleNotFoundException
import com.example.kotonowa.domain.model.reminderAt
import com.example.kotonowa.domain.repository.ReminderScheduler
import com.example.kotonowa.domain.repository.ScheduleRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import dagger.assisted.AssistedInject
import java.time.Instant
import java.time.temporal.ChronoUnit

/** 予約するときに渡す値の名札。打ち間違い防止のため定数にする（grammar §4-(52)）。 */
const val KEY_TITLE = "title"
const val KEY_MESSAGE = "message"
const val KEY_NOTIFICATION_ID = "notificationId"

/** Step 56：どの予定のリマインダーか。鳴る直前に予定を読み直すのに使う（Step 55 以前の予約には入っていない） */
const val KEY_ITEM_ID = "itemId"

/**
 * 予約した時刻に OS から呼ばれ、通知を 1 つ出す（grammar §8-(103)）。
 *
 * Worker は OS が作るクラスなので、コンストラクタに自由な引数を足せない。
 * 通知に出す文言は予約時に渡し、ここでは [inputData] から名札で取り出す。
 *
 * @HiltWorker / @AssistedInject は「OS が作るときに Hilt が割り込む」仕掛け（grammar §8-(104)）。
 * @Assisted の 2 つは OS から、それ以外（Step 56 で足す 2 つ）は Hilt から届く。
 *
 * Step 56：鳴らす直前に予定を読み直す。予約したあとで予定が消された・日時が変わった場合に、
 * 古い内容のまま鳴らないようにするため（関数が写しを書き換えても、端末の予約はそれを知らない）。
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    // TODO(56-C-1) Hilt から予定の窓口〔型〕ScheduleRepository を受け取り、doWork の中で使えるよう箱にしておく
    //   お手本（ほかの頭脳のコンストラクタ）：private val scheduleRepository: ScheduleRepository,
    private val scheduleRepository: ScheduleRepository,
    // TODO(56-C-2) 同じ形で、予約係〔型〕ReminderScheduler を受け取る（箱の名前は reminderScheduler）
    private val reminderScheduler: ReminderScheduler,
    // Step 83：自分のリマインダー設定（何分前か）の窓口（Claude）
    private val reminderSettingRepository: ReminderSettingRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {

        // ★1 予約時に渡された値を名札で取り出す。無ければ予約の作り方が間違っている＝
        //     やり直しても直らないので、Result.retry() ではなく「失敗」で終える
        // Step 56：読み直した予定の新しい題名に差し替えることがあるので var（あとから入れ替えられる箱）
        var title = inputData.getString(KEY_TITLE) ?: return Result.failure()
        val message = inputData.getString(KEY_MESSAGE) ?: ""
        val notificationId = inputData.getInt(KEY_NOTIFICATION_ID, 0)

        // Android 13 以降は許可が無いと通知を出せない（grammar §8-(100)）。
        // 出せないだけでやり直す意味は無いので、ここも失敗として終える。
        // ⚠️ この許可は Android 13 で新しくできたもの。12 以下には存在せず、聞くといつも「いいえ」が返るので、
        //   13 より前は確かめずに出してよい（その頃は許可が要らない）。この条件が無いと 12 以下で通知が 1 つも出なかった（Step 79）
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return Result.failure()

        // Step 56：どの予定の予約か。Step 55 以前の予約には入っていないので、無ければ読み直さずに今までどおり鳴らす
        val itemId = inputData.getString(KEY_ITEM_ID)
        if (itemId != null) {
            // TODO(56-C-3) 誰の：予定の窓口〔箱〕scheduleRepository の ／ 何をする：〔係〕getItem で itemId の予定を 1 回読む
            //   答えは封筒（Result）のまま受け取る。お手本：ScheduleEditViewModel の load() の getItem の行
            val result = scheduleRepository.getItem(itemId)
            // 封筒の中の予定。読めなかったら null（grammar §4 の getOrNull）
            val item = result.getOrNull()
            if (item == null) {
                // 読めなかった。理由で分ける（grammar §6-(164)）
                val error = result.exceptionOrNull()
                // TODO(56-C-4) 理由が「消された」（56-B で作った〔型〕）なら、鳴らさずに成功で終える
                //   形：if (error is 〔型〕) return Result.success()
                if(error is ScheduleNotFoundException) return Result.success()
                // ルールに断られた（カレンダーから外された・ログアウトした）→ もう見られない予定なので鳴らさない（Claude が書いた）
                if (error is FirebaseFirestoreException &&
                    error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                ) return Result.success()
                // それ以外（電波が無い等）は、予約したときの題名のまま下で鳴らす
            } else {
                // TODO(56-C-5) 誰の：読み直した予定〔箱〕item の ／ 何をする：〔係〕reminderAt() で今の通知時刻を出す
                //   null（リマインダーが外された）なら鳴らさずに成功で終える。お手本：56-B-5 の行（終わり方だけ return Result.success()）
                // Step 83：今ログインしている人の「何分前か」を読み直す。別の人がログインしていれば、その人の分（たいてい無し）になる
                // TODO(83-C-3) 誰の：リマインダー設定の窓口〔箱〕reminderSettingRepository の ／ 何をする：〔係〕getMyReminder(itemId) で 1 回読む
                //   封筒から中身を取り出す（読めなければ null）。お手本：2 つ上の val item = result.getOrNull()
                val minutesBefore = reminderSettingRepository.getMyReminder(itemId).getOrNull()
                val notifyAt = item.reminderAt(minutesBefore) ?: return Result.success()
                // 「今から 1 分後」。WorkManager は数分遅れることがあるので、少しのずれでは予約し直さない
                val soon = Instant.now().plus(1, ChronoUnit.MINUTES)
                // TODO(56-C-6) 通知時刻 notifyAt が soon より後か（＝日時が後ろへずれた）。grammar §4-(84) の isAfter
                if (notifyAt.isAfter(soon)) {
                    // TODO(56-C-7) 誰の：予約係〔箱〕reminderScheduler の ／ 何をする：〔係〕schedule で item を予約し直す
                    reminderScheduler.schedule(item, minutesBefore)
                    return Result.success()
                }
                // TODO(56-C-8) 鳴らす題名〔箱〕title を、読み直した予定の題名に差し替える（題名が直されていても新しい方で鳴る）
                title = item.title
            }
        }

        val notification = NotificationCompat.Builder(
            applicationContext,
            // ★2 どの郵便受けに入れるか。NotificationChannels.kt で定義した定数
            CHANNEL_ID_REMINDER,
        )
            // ★3 これを忘れると、エラーも出ないまま通知が表示されない（grammar §8-(105)）
            .setSmallIcon(R.drawable.ic_stat_kotonowa)
            // ★4 太字の見出しに出す文字。上で取り出した箱
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .build()

        // ★5 実際に出す命令（grammar §8-(105)）
        NotificationManagerCompat.from(applicationContext)
            .notify(notificationId, notification)

        // ★6 ここまで来たら成功
        return Result.success()
    }
}
