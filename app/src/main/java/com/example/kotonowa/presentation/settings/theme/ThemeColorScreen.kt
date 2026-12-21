package com.example.kotonowa.presentation.settings.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.presentation.common.BackIconButton
import com.example.kotonowa.domain.model.ThemeColor
import com.example.kotonowa.ui.theme.KotonowaTheme
import com.example.kotonowa.ui.theme.colorScheme

/**
 * テーマの色を選ぶ画面（Step 70）。押した瞬間にアプリ全体の色が変わる（保存ボタンは無い）。
 *
 * @param onNavigateBack 「戻る」を押したときに鳴らす呼び鈴
 */
@Composable
fun ThemeColorScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ThemeColorViewModel = hiltViewModel(),
) {
    val themeColor by viewModel.themeColor.collectAsStateWithLifecycle()

    ThemeColorContent(
        selected = themeColor,
        onNavigateBack = onNavigateBack,
        onSelect = viewModel::select,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeColorContent(
    selected: ThemeColor,
    onNavigateBack: () -> Unit,
    onSelect: (ThemeColor) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("テーマの色") },
                navigationIcon = {
                    BackIconButton(onClick = onNavigateBack)
                },
            )
        },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            // 見本の丸は、今の明るい・暗いに合わせた色で描く（暗いテーマなら暗いテーマのときの主役の色）
            val dark = isSystemInDarkTheme()
            ThemeColor.entries.forEach { color ->
                ThemeColorRow(
                    color = color,
                    isSelected = color == selected,
                    dark = dark,
                    onClick = { onSelect(color) },
                )
            }
        }
    }
}

/** 1 色分の行：見本の丸（主役の色＋うすい色）・名前・選ばれているかの丸 */
@Composable
private fun ThemeColorRow(
    color: ThemeColor,
    isSelected: Boolean,
    dark: Boolean,
    onClick: () -> Unit,
) {
    val scheme = color.colorScheme(dark)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(scheme.primary, CircleShape),
        )
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(scheme.primaryContainer, CircleShape),
        )
        Text(
            text = color.label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        // 押せるのは行全体。丸は印として出すだけ（onClick = null）
        RadioButton(selected = isSelected, onClick = null)
    }
}

@Preview(showBackground = true)
@Composable
private fun ThemeColorContentPreview() {
    KotonowaTheme(themeColor = ThemeColor.SORA) {
        ThemeColorContent(selected = ThemeColor.SORA, onNavigateBack = {}, onSelect = {})
    }
}
