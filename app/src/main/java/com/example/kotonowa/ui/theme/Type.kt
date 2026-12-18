package com.example.kotonowa.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import com.example.kotonowa.R

// Step 61：アプリ全体のフォントを「M PLUS Rounded 1c」（角の丸いゴシック体）にする。
// フォントのファイルはアプリに入れず、初めて使うときに Google Play 開発者サービスから取り寄せる（ダウンロード式）。
// 届くまでの一瞬や、電波が無くて取り寄せられないときは、今までの標準フォントで表示される（grammar §3-(175)）

// フォントを届けてくれる係の連絡先（Claude が書いた）。
//   providerAuthority / providerPackage … 係の住所（Google Play 開発者サービス）
//   certificates … 係が本物か確かめる身分証明書（res/values/font_certs.xml）
private val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

// 61-B-1（Claude が記入） 取り寄せるフォントの名前。GoogleFont〔型〕の ( ) に、Google Fonts のサイトに載っている名前を文字（" "）で渡す
//   名前は "M PLUS Rounded 1c"（大文字・小文字・スペースまで 1 文字も違えずに。違うとエラーも出ず標準フォントのまま）
private val mPlusRounded = GoogleFont("M PLUS Rounded 1c")

// アプリで使うフォントの一家（太さ違いの 3 本をひとまとめにしたもの）
// 61-B-2（Claude が記入） 残りの 2 本。1 本目の Font(…) をお手本に、太さ（weight）だけ替える
//   2 本目 … FontWeight.Medium（ボタン・ラベルなど少し太い文字）
//   3 本目 … FontWeight.Bold（今日の日付・見出しなど太字）
val KotonowaFontFamily = FontFamily(
    Font(googleFont = mPlusRounded, fontProvider = fontProvider, weight = FontWeight.Normal),
    Font(googleFont = mPlusRounded, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = mPlusRounded, fontProvider = fontProvider, weight = FontWeight.Bold),
)

// Material3 が決めている文字の種類 15 個（大きさ・行間・太さ）の既定のまとまり。
// ここから「フォントだけ」差し替えたものを作るので、大きさなどは今までと変わらない
private val base = Typography()

// アプリ全体の文字の種類。Theme.kt の KotonowaTheme が MaterialTheme に渡す（typography = Typography）
val Typography = Typography(
    // 大きな数字・見出し（今は使っていないが、揃えておく）
    displayLarge = base.displayLarge.copy(fontFamily = KotonowaFontFamily),
    displayMedium = base.displayMedium.copy(fontFamily = KotonowaFontFamily),
    displaySmall = base.displaySmall.copy(fontFamily = KotonowaFontFamily),
    headlineLarge = base.headlineLarge.copy(fontFamily = KotonowaFontFamily),
    headlineMedium = base.headlineMedium.copy(fontFamily = KotonowaFontFamily),
    headlineSmall = base.headlineSmall.copy(fontFamily = KotonowaFontFamily),
    // 61-C（Claude が記入） 残りの 9 個。すぐ上の 6 行と同じ形で、左の名前と base.〇〇 の名前を揃える
    //   title … 上のバーの名前・行の題名 ／ body … 本文・メモ ／ label … ボタン・バッジ・時刻
    titleLarge = base.titleLarge.copy(fontFamily = KotonowaFontFamily),
    titleMedium = base.titleMedium.copy(fontFamily = KotonowaFontFamily),
    titleSmall = base.titleSmall.copy(fontFamily = KotonowaFontFamily),
    bodyLarge = base.bodyLarge.copy(fontFamily = KotonowaFontFamily),
    bodyMedium = base.bodyMedium.copy(fontFamily = KotonowaFontFamily),
    bodySmall = base.bodySmall.copy(fontFamily = KotonowaFontFamily),
    labelLarge = base.labelLarge.copy(fontFamily = KotonowaFontFamily),
    labelMedium = base.labelMedium.copy(fontFamily = KotonowaFontFamily),
    labelSmall = base.labelSmall.copy(fontFamily = KotonowaFontFamily),
)
