package com.example.kotonowa.domain.repository

import com.example.kotonowa.domain.model.ThemeColor
import kotlinx.coroutines.flow.StateFlow

/**
 * テーマの色の窓口（Step 70）。選んだ色はこの端末にだけ覚える（ログインしていなくても使える）。
 */
interface ThemeColorRepository {
    /** 今の色。アプリの一番外側（MainActivity）が見張り、変わったら全画面の色を塗り替える */
    val themeColor: StateFlow<ThemeColor>

    /** 色を選び直す。端末に保存し、themeColor にもすぐ流す */
    fun setThemeColor(color: ThemeColor)
}
