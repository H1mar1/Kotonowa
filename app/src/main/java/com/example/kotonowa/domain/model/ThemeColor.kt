package com.example.kotonowa.domain.model

/**
 * アプリ全体のイメージカラー（Step 70）。設定の「テーマの色」で選ぶ。
 *
 * @property label 画面に出す名前
 */
enum class ThemeColor(val label: String) {
    SAKURA("さくら"),
    SORA("そら"),
    WAKABA("わかば"),
    FUJI("ふじ"),
    MIKAN("みかん"),
}
