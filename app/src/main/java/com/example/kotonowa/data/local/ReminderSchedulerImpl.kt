package com.example.kotonowa.data.local

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.workDataOf
import kotlinx.coroutines.flow.first
import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.domain.model.reminderAt
import com.example.kotonowa.domain.repository.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * `ReminderScheduler` の約束を WorkManager で実際に果たすクラス（grammar §8-(106)）。
 *
 * WorkManager に触れるのはこのファイルまで。domain / presentation へは漏らさない。
 *
 * ⚠️ WorkManager は「だいたいこの頃」で動く仕組みで、時刻ぴったりは保証されない
 * （端末の省電力状態によっては数分遅れる）。分単位の正確さが要るようになったら
 * AlarmManager の setExactAndAllowWhileIdle に寄せる。
 */
@Singleton
class ReminderSchedulerImpl @Inject constructor(
    // @ApplicationContext ＝ 画面より長生きする「アプリ全体の Context」を配ってもらう印
    @ApplicationContext private val context: Context,
) : ReminderScheduler {

    override fun schedule(item: ScheduleItem, minutesBefore: Int?) {

        // 通知を出したい時刻。通知なし（null）なら、予約せずに古い予約を消して終わり
        // TODO(56-B-5) 誰の：予定〔箱〕item の ／ 何をする：〔係〕reminderAt() で通知時刻を出す。null なら予約を取り消して終わる
        //   （前はここに 10 行あった「何分前か → 基準の時刻 → 引き算」を、ScheduleItem.kt の reminderAt() に引っ越した）
        // TODO(83-C-2) reminderAt に「何分前か」を渡す（83-C-1 で引数を足した）。渡すのは引数〔箱〕minutesBefore
        val notifyAt = item.reminderAt(minutesBefore) ?: return cancel(item.id)

        // ★5 setInitialDelay は「時刻」ではなく「あとどれくらい」なので、今との差を出す
        //     （grammar §8-(106) の⚠️）
        val delayMillis = Duration.between(Instant.now(), notifyAt).toMillis()

        // 通知時刻が既に過ぎているなら予約しない（過去の通知は鳴らせない）
        if (delayMillis <= 0) return cancel(item.id)

        // Worker に渡す材料。単純な値しか渡せないので、予定そのものは渡さない
        val data = workDataOf(
            KEY_TITLE to item.title,
            KEY_MESSAGE to "まもなく始まります",
            // 通知 id は Int。予定ごとに別の通知にしたいので id から数値を作る
            KEY_NOTIFICATION_ID to item.id.hashCode(),
            // TODO(56-B-6) 名札 KEY_ITEM_ID で、予定の id を Worker に渡す（鳴る直前に読み直すため）。お手本は 2 行上の KEY_TITLE の行
            KEY_ITEM_ID to item.id,
        )

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            // ★6 何ミリ秒後に動かすか（grammar §8-(106)）
        .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            // 予定ごとに決まった名前。編集時に置き換え、削除時に取り消すために要る
            workName(item.id),
            // ★7 同じ名前の予約が既にあったら「古い方を捨てて置き換える」方針
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override suspend fun isScheduled(itemId: String): Boolean {
        val infos = WorkManager.getInstance(context)
            // TODO(56-B-7) 予約の名前で、その名前の予約の様子の一覧を見張る管をもらう。名前は cancel と同じ〔係〕workName(itemId)
            .getWorkInfosForUniqueWorkFlow(workName(itemId))
            // 見張る必要はないので、最初の 1 回だけもらう（grammar §2-(158)）
            .first()
        // TODO(56-B-8) 一覧の中に「まだ終わっていない（鳴っていない）予約」が 1 つでもあるか（grammar §4 の any・§8-(165)）
        //   誰の：予約の様子〔箱〕info の ／ 何をする：状態 state が「終わった」（isFinished）では「ない」
        return infos.any { info -> !info.state.isFinished }
    }

    override fun cancel(itemId: String) {
        // ★8 その名前の予約を取り消す命令（grammar §8-(106) の表）
        WorkManager.getInstance(context).cancelUniqueWork(workName(itemId))
    }
}

/** 予約の名前。予定 1 件につき 1 つに決まるようにする。 */
private fun workName(itemId: String) = "reminder_$itemId"
