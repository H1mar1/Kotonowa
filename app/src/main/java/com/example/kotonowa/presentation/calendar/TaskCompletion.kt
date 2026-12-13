package com.example.kotonowa.presentation.calendar

import com.example.kotonowa.domain.model.ScheduleItem
import com.example.kotonowa.domain.repository.ScheduleRepository
import java.time.Instant

/**
 * タスクの完了を切り替える（Step 21 → 55-F。ホームとタスク一覧の両方で使う）。
 *
 * Step 55-F：完了は元と写しで共通（要件定義書「つながった予定」）。だから写しのチェックが押されたら、
 * 写しではなく**元**を切り替える。元が変わると、サーバーの関数（55-B）が全部の写しへ書き写す。
 * ルールが「元のカレンダーで書き込める人か」を確かめる（元の update は今までどおり canEdit）。
 *
 * 新しい完了の状態は「押された行に見えている状態の反対」。元を読み直した値の反対にしないのは、
 * 関数の書き写しが遅れていて写しと元がずれている瞬間でも、押した人が見ていたとおりに切り替えるため。
 *
 * @return 切り替えられたか（失敗したら画面が「更新できませんでした」を出す）
 */
suspend fun toggleTaskCompleted(scheduleRepository: ScheduleRepository, task: ScheduleItem.Task): Result<Unit> {
    val newValue = !task.isCompleted
    val from = task.linkedFrom

    // 切り替える相手：ふつうのタスクなら自分、写しなら元（Claude が書いた）
    val target: ScheduleItem.Task = if (from == null) {
        task
    } else {
        // 元を 1 回読む。読めない・タスクではない（元が予定に切り替えられた）なら切り替えない
        val original = scheduleRepository.getItem(from).getOrElse { e -> return Result.failure(e) }
        original as? ScheduleItem.Task ?: return Result.failure(IllegalStateException("元の予定はタスクではありません"))
    }

    // TODO(55-F-1) 相手（target）の完了を newValue に、updatedAt を今に変えたものを、上書き保存する（その答えを返す）
    //   今までの toggleCompleted の中身（task.copy(isCompleted = …, updatedAt = Instant.now()) → updateItem）と同じ形。
    //   copy するのが task ではなく target、完了の値が !task.isCompleted ではなく newValue
    return scheduleRepository.updateItem(target.copy(
        isCompleted = newValue,
        updatedAt = Instant.now()
    ))
}
