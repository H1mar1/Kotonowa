package com.example.kotonowa.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Step 63-B：カレンダーの日曜（赤）と土曜（青）の色。Claude が書いた。
// Material3 の色の役割（primary など）には「日曜」「土曜」が無いので、ColorScheme に後から生やす（拡張プロパティ。grammar §1-㊱・§4-(135)）。
// 画面からは MaterialTheme.colorScheme.sunday のように、ほかの色と同じ書き方で読める。

private val LightSaturday = Color(0xFF3F6FB5)   // 明るい背景で読める青
private val DarkSaturday = Color(0xFFA9C7FF)    // 暗い背景で読める明るい青

/** 日曜の文字の色。エラーの赤（明るい・暗いテーマごとに読みやすい赤が入っている）を借りる。 */
val ColorScheme.sunday: Color
    get() = error

/**
 * 土曜の文字の色。背景が暗ければ（＝暗いテーマ）明るい青、そうでなければ濃い青。
 * luminance() は色の明るさ（0＝真っ黒〜1＝真っ白）。
 */
val ColorScheme.saturday: Color
    get() = if (background.luminance() < 0.5f) DarkSaturday else LightSaturday

// Step 72：期限切れのタスクの棒の色（Claude）。
// 暗いテーマの error（#FFB4AB）は淡いピンクで、テーマの色「みかん」の淡い橙（#FFB785）と明るさがほぼ同じなので見分けにくかった。
// 暗いテーマだけ、どのテーマの色とも重ならない濃い赤にする。明るいテーマはこれまでどおり error。
private val DarkOverdue = Color(0xFFFF5449)

/** 期限切れのタスクの棒の色 */
val ColorScheme.overdue: Color
    get() = if (background.luminance() < 0.5f) DarkOverdue else error
