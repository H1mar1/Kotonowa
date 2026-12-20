package com.example.kotonowa.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.kotonowa.domain.model.ThemeColor

// Step 62：暗いテーマ（端末をダークモードにしたとき）の色の割り当て。Claude が書いた（下の LightColorScheme のお手本）。
//   左（primary など）は Material3 が決めた「色の役割」の名前（darkColorScheme の引数の名前）、右は Color.kt で作った〔箱〕
private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    inversePrimary = DarkInversePrimary,
    surfaceDim = DarkSurfaceDim,
    surfaceBright = DarkSurfaceBright,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
)

// 明るいテーマの色の割り当て
// TODO(62-A) 主役の 4 つ。すぐ上の DarkColorScheme の 4 行をお手本に、右の〔箱〕を Dark〜 から Light〜 に替える
//   左の名前と右の〔箱〕の名前（Light のあと）を必ず揃える（取り違えてもビルドは通り、ボタンの文字が見えなくなったりする）
private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    inversePrimary = LightInversePrimary,
    surfaceDim = LightSurfaceDim,
    surfaceBright = LightSurfaceBright,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
)

/**
 * Step 70：テーマの色と明るい・暗いの組み合わせから、使う色一式を選ぶ（Claude）。
 * 色を選ぶ画面の見本の丸でも使うので、外から呼べるようにしてある。
 */
fun ThemeColor.colorScheme(darkTheme: Boolean): ColorScheme = when (this) {
    ThemeColor.SAKURA -> if (darkTheme) DarkColorScheme else LightColorScheme
    ThemeColor.SORA -> if (darkTheme) SoraDarkColorScheme else SoraLightColorScheme
    ThemeColor.WAKABA -> if (darkTheme) WakabaDarkColorScheme else WakabaLightColorScheme
    ThemeColor.FUJI -> if (darkTheme) FujiDarkColorScheme else FujiLightColorScheme
    ThemeColor.MIKAN -> if (darkTheme) MikanDarkColorScheme else MikanLightColorScheme
}

/**
 * @param themeColor アプリ全体のイメージカラー（Step 70）。MainActivity が端末に覚えた色を渡す。Preview などでは省略してさくら
 */
@Composable
fun KotonowaTheme(
    themeColor: ThemeColor = ThemeColor.SAKURA,
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Step 62：壁紙から色を取る仕組み（Android 12 以上の Dynamic Color）を使うか。
    // TODO(62-B) Kotonowa の「さくら」の色をどの端末でも出したいので、使わない（はい／いいえ の「いいえ」）
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        else -> themeColor.colorScheme(darkTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}