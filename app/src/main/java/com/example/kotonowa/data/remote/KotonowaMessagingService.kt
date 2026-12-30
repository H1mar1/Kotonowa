package com.example.kotonowa.data.remote

import com.example.kotonowa.domain.repository.ReminderSettingRepository
import com.example.kotonowa.R
import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.kotonowa.MainActivity
import com.example.kotonowa.data.local.CHANNEL_ID_PUSH
import com.example.kotonowa.domain.model.ScheduleNotFoundException
import com.example.kotonowa.domain.repository.AuthRepository
import com.example.kotonowa.domain.repository.PushTokenRepository
import com.example.kotonowa.domain.repository.ReminderScheduler
import com.example.kotonowa.domain.repository.ScheduleRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

/**
 * Cloud Functions（Step 43 / 44）が送る中身の名札。送る側の TypeScript と同じ文字列にする
 * （打ち間違えても静かに読めないだけなので定数にする。grammar §4-(52)）。
 */
const val KEY_PUSH_TITLE = "title"
const val KEY_PUSH_BODY = "body"

/** Step 50：チャットの通知だけに載っている「どのカレンダーのトークか」の名札（Functions の KEY_PUSH_CHAT_CALENDAR_ID と同じ綴り） */
const val KEY_PUSH_CHAT_CALENDAR_ID = "chatCalendarId"

/** Step 50：通知 → MainActivity へ渡す依頼書（Intent）に付ける、トーク画面のカレンダー id の名札（grammar §8-(150)） */
const val EXTRA_CHAT_CALENDAR_ID = "com.example.kotonowa.CHAT_CALENDAR_ID"

/** Step 51-I：DM の通知だけに載っている「どの DM の部屋か」の名札（Functions の KEY_PUSH_DM_CHAT_ID と同じ綴り） */
const val KEY_PUSH_DM_CHAT_ID = "dmChatId"

/** Step 51-I：通知 → MainActivity へ渡す依頼書に付ける、DM の部屋の id の名札（EXTRA_CHAT_CALENDAR_ID と同じ考え方） */
const val EXTRA_DM_CHAT_ID = "com.example.kotonowa.DM_CHAT_ID"

/**
 * Step 56：関数 refreshReminders が送る「この予定のリマインダーを確かめ直して」の見えない合図の名札
 * （Functions の KEY_PUSH_REMINDER_ITEM_ID / KEY_PUSH_REMINDER_DELETED と同じ綴り）。
 * 見出しが無いので、この合図は通知として画面に出さない
 */
const val KEY_PUSH_REMINDER_ITEM_ID = "reminderItemId"
const val KEY_PUSH_REMINDER_DELETED = "reminderDeleted"

/**
 * プッシュ通知を受け取る係（Step 42。grammar §8-(136)）。
 *
 * Firebase から呼ばれる入口は 2 つ。
 * - [onNewToken] … この端末の住所（FCM トークン）が新しくなったとき
 * - [onMessageReceived] … 通知が届いたとき
 *
 * Worker と同じく OS（と Firebase）が作るクラスなので、コンストラクタに材料を足せない。
 * そこで @AndroidEntryPoint ＋ @Inject lateinit var で、Hilt に「作られたあとで」材料を配ってもらう（grammar §8-(137)）。
 */
@AndroidEntryPoint
class KotonowaMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var pushTokenRepository: PushTokenRepository

    // TODO(56-D-1) Step 56：予定の窓口〔型〕ScheduleRepository を Hilt から配ってもらう（箱の名前は scheduleRepository）
    //   お手本：すぐ上の 2 行（@Inject と lateinit var 〔箱〕: 〔型〕）
    @Inject
    lateinit var  scheduleRepository: ScheduleRepository

    // Step 83：自分のリマインダー設定（Claude）
    @Inject
    lateinit var reminderSettingRepository: ReminderSettingRepository

    // TODO(56-D-2) 同じ形で、予約係〔型〕ReminderScheduler（箱の名前は reminderScheduler）
    @Inject
    lateinit var reminderScheduler:ReminderScheduler

    // この係専用の「裏で走らせる場所」。ViewModel ではないので viewModelScope が無く、自分で作る。
    // 係が片付けられるとき（onDestroy）に止める（grammar §8-(138)）
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * 住所が新しくなったら、名刺の住所も更新する。
     * 住所は「アプリを入れ直した」「Firebase の都合」などで変わることがある。
     * ホームを開いたときにも登録しているが（Step 41-C）、ホームを開かないまま住所が変わった場合の取りこぼしを防ぐ。
     */
    override fun onNewToken(token: String) {
        // ログインしていなければ名刺が無い（書き込む権限も無い）ので何もしない。次にホームを開いたとき登録される
        val myUid = authRepository.currentUser?.uid ?: return

        scope.launch {
            // TODO(42-B-1) 誰の：宛先の登録係の ／ 何をする：自分（myUid）の名刺に、この端末の住所を登録する（41-C-1 と同じ 1 行）
            pushTokenRepository.registerToken(myUid)
        }
    }

    /**
     * 通知が届いたら、見出しと本文を取り出して画面に出す。
     *
     * 届く中身は 2 種類ある。
     * - message.data … 自分たちで決めた名札つきの中身（Step 43 以降の Functions はこちらで送る）
     * - message.notification … Firebase コンソールの「テスト送信」が使う形（42-D の確認で使う）
     * どちらから来ても出せるよう、data を先に見て、無ければ notification を見る。
     */
    override fun onMessageReceived(message: RemoteMessage) {
        // Step 56：リマインダーの見えない合図なら、予約を確かめ直して終わる（通知は出さない）
        // TODO(56-D-3) 届いた中身の表〔箱〕message.data から、名札 KEY_PUSH_REMINDER_ITEM_ID の値を取り出す（無ければ null のまま）
        //   お手本：下の chatCalendarId の行（名札だけ違う）
        val reminderItemId = message.data[KEY_PUSH_REMINDER_ITEM_ID]
        if (reminderItemId != null) {
            // TODO(56-D-4) 名札 KEY_PUSH_REMINDER_DELETED の値が文字 "true" と等しいか（Boolean にする）
            //   関数は "true" / "false" の文字で送ってくる（data に載せられるのは文字だけ）
            val deleted = message.data[KEY_PUSH_REMINDER_DELETED] == "true"
            // 終わるまで待ってから戻る（grammar §2-(166)。この入口は裏の作業場で呼ばれるので、待っても画面は固まらない）
            // scope.launch にしないのは、戻った直後に係が片付けられ（onDestroy）、途中で止められることがあるため
            runBlocking { refreshReminder(reminderItemId, deleted) }
            return
        }

        // 本文：data の body → 無ければ notification の body → それも無ければ空文字
        //   message.data は Map（grammar §4-㉟）。[名札] で取り出すと、無いときは null
        val body = message.data[KEY_PUSH_BODY] ?: message.notification?.body ?: ""

        // TODO(42-B-2) 見出しも上の本文と同じ形で取り出す。ただし最後は「無ければ通知を出さずに終わる」
        //   使う名札は KEY_PUSH_TITLE、notification 側は title。最後の「それも無ければ」は "" ではなく return
        //   （見出しの無い通知は出さない。ReminderWorker の ★1 と同じ考え方）
        val title = message.data[KEY_PUSH_TITLE] ?: message.notification?.title ?: return

        // Step 50：チャットの通知なら、どのカレンダーのトークか。予定・招待の通知には載っていないので null
        // TODO(50-F-1) message.data から、名札 KEY_PUSH_CHAT_CALENDAR_ID の値を取り出す（すぐ上の body の行の最初の部分と同じ形。
        //   無ければ null のままでよいので、?: は付けない）
        val chatCalendarId = message.data[KEY_PUSH_CHAT_CALENDAR_ID]

        // Step 51-I：DM の通知なら、どの DM の部屋か。グループ・予定・招待の通知には載っていないので null
        // TODO(51-I-1) 誰の：届いた中身の表〔箱〕message.data の ／ 何をする：名札〔箱〕KEY_PUSH_DM_CHAT_ID の値を取り出す
        //   お手本はすぐ上の chatCalendarId の行（名札だけ違う）
        val dmChatId = message.data[KEY_PUSH_DM_CHAT_ID]

        showNotification(title, body, chatCalendarId, dmChatId)
    }

    /**
     * @param chatCalendarId チャットの通知なら、そのカレンダーの id（Step 50）。押されたらそのトーク画面を開く。null ならアプリを開くだけ
     * @param dmChatId DM の通知なら、その DM の部屋の id（Step 51-I）。押されたらその DM を開く
     */
    private fun showNotification(title: String, body: String, chatCalendarId: String?, dmChatId: String?) {
        // Android 13 以降は許可が無いと出せない（grammar §8-(100)。ReminderWorker と同じ）
        // ⚠️ この許可は Android 13 で新しくできたもの。12 以下には存在せず、聞くといつも「いいえ」が返るので、
        //   13 より前は確かめずに出してよい（その頃は許可が要らない）。この条件が無いと 12 以下で通知が 1 つも出なかった（Step 79）
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return

        // 通知 id は「今の時刻」から作る。届いた通知が前の通知を上書きせず、並んで出る（grammar §8-(105) の ⚠️）
        val notificationId = System.currentTimeMillis().toInt()

        // 通知をタップしたらアプリを開く（grammar §8-(139)）
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            // Step 50：チャットの通知なら、依頼書に「このカレンダーのトークを開いて」を書き添える（grammar §8-(150)）
            if (chatCalendarId != null) {
                // TODO(50-F-2) 依頼書に、名札 EXTRA_CHAT_CALENDAR_ID で chatCalendarId を書き添える（putExtra(名札, 値)。§8-(150)）
                putExtra(EXTRA_CHAT_CALENDAR_ID, chatCalendarId)
            }
            // Step 51-I：DM の通知なら、依頼書に「この DM を開いて」を書き添える
            if (dmChatId != null) {
                // TODO(51-I-2) 依頼書に、名札〔箱〕EXTRA_DM_CHAT_ID で dmChatId〔箱〕を書き添える
                //   お手本はすぐ上の putExtra(EXTRA_CHAT_CALENDAR_ID, chatCalendarId)（名札と値だけ違う）
                putExtra(EXTRA_DM_CHAT_ID,dmChatId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            // 通知ごとに違う番号にする（Step 50。Claude が書いた）。同じ 0 のままだと、2 つ目の通知の依頼書が
            // 1 つ目と「同じもの」と見なされ、書き添えた id が古いまま（別のトークが開く）になる（grammar §8-(150)）
            notificationId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        val notification = NotificationCompat.Builder(
            this,
            // TODO(42-B-3) どの郵便受けに入れるか：42-A で作ったプッシュ通知用の id（ReminderWorker の ★2 はリマインダー用）
            CHANNEL_ID_PUSH,
        )
            .setSmallIcon(R.drawable.ic_stat_kotonowa)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(this)
            .notify(notificationId, notification)
    }

    /**
     * Step 56：この端末にその予定のリマインダーの予約があれば、今の予定に合わせて付け直す・取り消す。
     * 予約が無ければ何もしない（合図は作った人・書いた人の全端末に届くので、予約していない端末で予約を増やさないため）。
     *
     * @param deleted 予定が消されたなら true（読み直さずに取り消す）
     */
    private suspend fun refreshReminder(itemId: String, deleted: Boolean) {
        // Step 83：「この端末に予約があるときだけ」の確かめはやめた（Claude）。設定は人ごとに Firestore にあるので、
        //   同じ人のどの端末でも読み直せば正しく予約できる（別の端末で付けたリマインダーも、この合図で届く）

        if (deleted) {
            // TODO(56-D-6) 誰の：予約係〔箱〕reminderScheduler の ／ 何をする：〔係〕cancel で itemId の予約を取り消す
            reminderScheduler.cancel(itemId)
            return
        }

        // 予定を読み直して付け直す。schedule はリマインダーなし・時刻が過ぎた場合は取り消してくれる（Step 26）
        scheduleRepository.getItem(itemId)
            // TODO(56-D-7) 読めたら：誰の：〔箱〕reminderScheduler の ／ 何をする：〔係〕schedule で item を予約し直す
            // Step 83：何分前かは自分の設定から読む（読めなければ null ＝ 予約を取り消す）
            // TODO(83-C-4) schedule の 2 つ目に、自分の何分前を渡す。83-C-3 と同じ式（誰の：reminderSettingRepository の ／ getMyReminder(itemId) → getOrNull()）
            .onSuccess { item -> reminderScheduler.schedule(item, reminderSettingRepository.getMyReminder(itemId).getOrNull()) }
            // TODO(56-D-8) 読めなかった理由が「消された」（〔型〕ScheduleNotFoundException）なら、予約を取り消す
            //   形：if (〔箱〕e is 〔型〕) 〔取り消す 1 行。56-D-6 と同じ〕。電波が無いだけなら何もしない（56-C が鳴る直前に確かめる）
            .onFailure { e -> if (e is ScheduleNotFoundException) reminderScheduler.cancel(itemId) }
    }

    override fun onDestroy() {
        // 係が片付けられるとき、裏で走っている作業も止める
        scope.cancel()
        super.onDestroy()
    }
}
