package com.example.kotonowa.presentation.calendar

/**
 * Step 66：ある日が期限のタスクの量（Claude が書いた）。升目の数字の下の棒（TaskLoadBar）の太さと色を決めるのに使う。
 *
 * 2 つに分けて持つのは、「全部完了（ごく薄い細線）」と「タスクが無い（棒なし）」を見分けるため。
 * 未完了の数だけだと、どちらも 0 になって区別できない。
 *
 * @param openCount 未完了の数（棒の太さはこれで決まる）
 * @param doneCount 完了した数
 */
data class TaskLoad(
    val openCount: Int,
    val doneCount: Int,
)
