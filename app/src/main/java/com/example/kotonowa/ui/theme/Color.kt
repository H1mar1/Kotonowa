package com.example.kotonowa.ui.theme

import androidx.compose.ui.graphics.Color

// Step 62：Kotonowa の色「さくら」（くすみピンク #B05A6E が主役）。Claude が組んだ。
// Material3 の色の役割（primary / surface など）ごとに、明るいテーマ用（Light〜）と暗いテーマ用（Dark〜）を用意する。
// 背景色と文字色は必ずペア（〇〇 と on〇〇）。on〇〇 は「〇〇の上に乗せる文字の色」（Step 16-D-3-d と同じ考え方）

// ── 明るいテーマ ──
// 主役：ボタン・選択中の日・「＋」など
val LightPrimary = Color(0xFFB05A6E)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFFD9DF)      // うすいさくら：自分の吹き出し・予定のバッジ
val LightOnPrimaryContainer = Color(0xFF3F0019)
// 脇役：主役より控えめに使う色
val LightSecondary = Color(0xFF75565C)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFD9E0)
val LightOnSecondaryContainer = Color(0xFF2C151A)
// そえ色：タスクのバッジなど、主役と区別したいもの
val LightTertiary = Color(0xFF7A5733)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDDB9)
val LightOnTertiaryContainer = Color(0xFF2C1700)
// エラー
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)
// 背景・面・枠線
val LightBackground = Color(0xFFFFF8F7)            // ほんのり暖かい白
val LightOnBackground = Color(0xFF22191B)
val LightSurface = Color(0xFFFFF8F7)
val LightOnSurface = Color(0xFF22191B)
val LightSurfaceVariant = Color(0xFFF3DDE0)        // 相手の吹き出し・完了タスクのバッジ
val LightOnSurfaceVariant = Color(0xFF524346)
val LightOutline = Color(0xFF847376)
val LightOutlineVariant = Color(0xFFD6C2C5)
val LightInverseSurface = Color(0xFF382E30)
val LightInverseOnSurface = Color(0xFFFEEDEF)
val LightInversePrimary = Color(0xFFFFB1C1)
val LightSurfaceDim = Color(0xFFE7D6D8)
val LightSurfaceBright = Color(0xFFFFF8F7)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFFFF0F2)
val LightSurfaceContainer = Color(0xFFFBEAEC)      // 下のタブ・トーク一覧の行
val LightSurfaceContainerHigh = Color(0xFFF5E4E6)
val LightSurfaceContainerHighest = Color(0xFFEFDFE1)

// ── 暗いテーマ（端末をダークモードにしたとき）──
val DarkPrimary = Color(0xFFFFB1C1)
val DarkOnPrimary = Color(0xFF5E1129)
val DarkPrimaryContainer = Color(0xFF8F4256)
val DarkOnPrimaryContainer = Color(0xFFFFD9DF)
val DarkSecondary = Color(0xFFE3BDC3)
val DarkOnSecondary = Color(0xFF422930)
val DarkSecondaryContainer = Color(0xFF5B3F45)
val DarkOnSecondaryContainer = Color(0xFFFFD9E0)
val DarkTertiary = Color(0xFFEBBE90)
val DarkOnTertiary = Color(0xFF462A08)
val DarkTertiaryContainer = Color(0xFF5F401D)
val DarkOnTertiaryContainer = Color(0xFFFFDDB9)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)
val DarkBackground = Color(0xFF191113)
val DarkOnBackground = Color(0xFFEFDFE1)
val DarkSurface = Color(0xFF191113)
val DarkOnSurface = Color(0xFFEFDFE1)
val DarkSurfaceVariant = Color(0xFF524346)
val DarkOnSurfaceVariant = Color(0xFFD6C2C5)
val DarkOutline = Color(0xFF9F8C8F)
val DarkOutlineVariant = Color(0xFF524346)
val DarkInverseSurface = Color(0xFFEFDFE1)
val DarkInverseOnSurface = Color(0xFF382E30)
val DarkInversePrimary = Color(0xFFB05A6E)
val DarkSurfaceDim = Color(0xFF191113)
val DarkSurfaceBright = Color(0xFF413739)
val DarkSurfaceContainerLowest = Color(0xFF140C0E)
val DarkSurfaceContainerLow = Color(0xFF22191B)
val DarkSurfaceContainer = Color(0xFF261D1F)
val DarkSurfaceContainerHigh = Color(0xFF312829)
val DarkSurfaceContainerHighest = Color(0xFF3C3234)
