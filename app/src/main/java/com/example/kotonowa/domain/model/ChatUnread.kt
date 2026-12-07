package com.example.kotonowa.domain.model

import java.time.Instant

/**
 * 未読か（Step 52-C で ChatListViewModel に書き、52-D でここへ引っ越した）。最後の発言の時刻と、最後に読んだ時刻を比べる。
 *
 * トーク一覧の頭脳（行ごとの赤い点）と、下のタブの頭脳（チャットのタブの赤い点。52-D）の 2 か所が使う。
 * 片方にだけ置いてもう片方に写すと、決まりを変えるとき（例：自分の発言は未読にしない）に直し忘れるので、1 か所にまとめた。
 * 画面にも Firestore にも関係しない「決まり」なので domain に置く（domain は何にも依存しない。CLAUDE.md の依存の向き）。
 *
 * クラスの { } の外に書いた関数（トップレベル関数）。誰の係でもないので、isUnread(…) と名前だけで呼べる（import は要る）。
 *
 * @param lastMessageAt そのトークの最後の発言の時刻（まだ誰も話していなければ null）
 * @param readAt 自分がそのトークを最後に読んだ時刻（一度も開いていなければ null）
 */
fun isUnread(lastMessageAt: Instant?, readAt: Instant?): Boolean {
    // ① まだ誰も話していない（発言が無い）→ 読むものが無いので、未読ではない
    if (lastMessageAt == null) return false
    // ② 発言はあるのに、一度も開いていない → 未読
    if (readAt == null) return true
    // ③ 両方ある → 最後の発言が、最後に読んだ時刻より「後」なら未読（grammar §4-(144)。後の時刻ほど大きい）
    return lastMessageAt > readAt
}
