package com.example.kotonowa.presentation.settings.theme

import androidx.lifecycle.ViewModel
import com.example.kotonowa.domain.model.ThemeColor
import com.example.kotonowa.domain.repository.ThemeColorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * テーマの色を選ぶ画面の頭脳（Step 70）。
 * 今の色は窓口の StateFlow をそのまま見せる（自分で箱を持たない。選び直すと窓口が新しい色を流してくる）。
 */
@HiltViewModel
class ThemeColorViewModel @Inject constructor(
    private val themeColorRepository: ThemeColorRepository,
) : ViewModel() {

    val themeColor: StateFlow<ThemeColor> = themeColorRepository.themeColor

    fun select(color: ThemeColor) {
        themeColorRepository.setThemeColor(color)
    }
}
