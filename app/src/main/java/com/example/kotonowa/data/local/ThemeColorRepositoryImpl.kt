package com.example.kotonowa.data.local

import android.content.Context
import androidx.core.content.edit
import com.example.kotonowa.domain.model.ThemeColor
import com.example.kotonowa.domain.repository.ThemeColorRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * テーマの色を端末の中（SharedPreferences）に覚える係（Step 70）。
 *
 * SharedPreferences は「端末の中の小さなメモ帳」。最初の 1 回の読み込みが一瞬で終わる（待たずに読める）ので、
 * アプリを開いた瞬間から選んだ色で描ける（読み込みを待つ仕組みだと、一瞬さくら色が出てから切り替わる）。
 */
@Singleton
class ThemeColorRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
) : ThemeColorRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // 保存されている名前を ThemeColor に戻す。無い・知らない名前（将来消した色など）ならさくら
    private val _themeColor = MutableStateFlow(
        ThemeColor.entries.firstOrNull { color -> color.name == prefs.getString(KEY_THEME_COLOR, null) }
            ?: ThemeColor.SAKURA,
    )
    override val themeColor: StateFlow<ThemeColor> = _themeColor.asStateFlow()

    override fun setThemeColor(color: ThemeColor) {
        prefs.edit { putString(KEY_THEME_COLOR, color.name) }
        _themeColor.value = color
    }

    private companion object {
        const val PREFS_NAME = "kotonowa_settings"
        const val KEY_THEME_COLOR = "theme_color"
    }
}
