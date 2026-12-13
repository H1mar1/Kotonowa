package com.example.kotonowa.domain.model

/**
 * Step 56：「その予定・タスクの書類が無い（消された）」ことを表すエラー。
 *
 * getItem が失敗する理由は「消された」と「電波が無い」などいろいろある。
 * リマインダーを鳴らす係は、消されたなら鳴らさない・電波が無いだけなら鳴らす、と分けたいので、
 * 「消された」だけをこの専用の種類で投げる（grammar §6-(164)）。
 * AuthException（ログインの失敗）と同じく、Firebase を知らない domain に置く。
 *
 * @param itemId 見つからなかった予定の id（記録を見て調べるとき用）
 */
// TODO(56-B-1) 〔型〕Exception を受け継いだ、自分の種類のエラーを作る。
//   受け取るのは itemId〔箱〕（String）の 1 つ。親の Exception には「何が起きたか」の一言を渡す
//   お手本：AuthException.kt の class AuthException(…) : Exception(message, cause)
class ScheduleNotFoundException(itemId: String) : Exception("予定が見つかりません(id=$itemId)")
