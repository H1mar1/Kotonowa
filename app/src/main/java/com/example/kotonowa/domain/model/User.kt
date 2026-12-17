package com.example.kotonowa.domain.model

/**
 * アプリの中で扱うユーザー情報。
 *
 * Firebase の `FirebaseUser` をそのまま画面まで持ち回すと、
 * 「Firebase をやめる」となったときに画面のコードまで書き直しになる。
 * そのため Firebase に依存しない自前の形に詰め替えて使う。
 */
data class User(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?,
    // Step 58：絵文字のアイコンと、その背景色（"#4CAF50" のような文字）。写真があれば写真を優先して出す。
    //   ログインの通行証（Firebase Auth）は持っていない項目なので、名刺（users）から読んだときだけ入る。
    //   既定値 null にしておくと、今までの User(…) の書き方（AuthRepositoryImpl など）を 1 文字も変えずに済む
    // TODO(58-B-1) 絵文字〔箱〕iconEmoji と背景色〔箱〕iconColor を足す。どちらも「無いこともある文字」で、既定値は null
    //   お手本：すぐ上の val photoUrl: String?,（後ろに = null を付ける）
    val iconEmoji: String? = null,
    val iconColor: String? = null,
)
