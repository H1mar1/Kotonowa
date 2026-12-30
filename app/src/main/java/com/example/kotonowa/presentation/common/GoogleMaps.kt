package com.example.kotonowa.presentation.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.example.kotonowa.domain.model.Place
import java.net.URLEncoder

/**
 * Step 81-C：場所を Google マップで開く係（2 つ）。
 *
 *  ① googleMapsUrl()  … 場所カードから「Google マップのこの場所」の住所（URL）を組み立てる。文字を作るだけで、何も開かない
 *  ② openInGoogleMaps … ① の URL を Android に渡して開いてもらう。Google マップのアプリがあればアプリ、無ければブラウザで開く
 *
 * 2 つに分けたのは、① が「文字を作るだけ」で端末が要らず、テスト（app/src/test の GoogleMapsUrlTest）で確かめられるから。
 *
 * URL の形は Google が決めている「Maps URLs」：https://www.google.com/maps/search/?api=1&query=〇〇
 *  - 点があるとき  … query=35.658,139.701（緯度,経度）→ その点にピン
 *  - 点が無いとき  … query=渋谷駅（を URL 用に変換したもの）→ 名前で検索
 * API キーは要らない（地図の部品ではなく、Google マップに「ここを見せて」と頼むだけなので無料）。
 */
fun Place.googleMapsUrl(): String {
    val query = if (hasPoint) {
        // TODO(81-C-1) 「35.658,139.701」の形の文字を作る。
        //   誰の：この場所カード本人の〔箱〕latitude と longitude を ／ 何をする：間に , を挟んで 1 つの文字にする
        //   お手本：Step 36-A の招待状の id "${calendarId}_$email"（文字の中に $ で〔箱〕を差し込む。§4-㉖）
        //   ここは本人の中なので、左に place. などは要らない（§4-㊲）
        "${latitude},${longitude}"
    } else {
        // 日本語や空白は URL にそのまま入れられないので、URL 用の文字（%E6%B8%8B… など）に変換する（Claude）
        URLEncoder.encode(name, "UTF-8")
    }
    return "https://www.google.com/maps/search/?api=1&query=$query"
}

/**
 * ② 場所を Google マップで開く。詳細画面（81-E）とトークのカード（81-F）から呼ぶ。
 *
 * Context（コンテキスト）は「今動いているアプリの窓口」。画面からは LocalContext.current で受け取れる（81-E で使う）。
 */
fun Context.openInGoogleMaps(place: Place) {
    // 「この住所を見せて」という依頼書（grammar §8-(139) の Intent。今回は開く画面ではなく、見せてほしい住所を渡す）
    // TODO(81-C-2) 依頼書の 2 つ目。誰の：〔箱〕place の ／ 何をする：上の〔係〕googleMapsUrl() で URL の文字を作り、
    //   〔係〕toUri() で Android が読める住所の形にする（grammar §8-(187)）。〔係〕を 2 つ、. でつなぐ
    val intent = Intent(Intent.ACTION_VIEW, place.googleMapsUrl().toUri())
    try {
        startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // 開けるアプリ（Google マップもブラウザも）が 1 つも無い端末。落とさずに一言だけ出す（Claude）
        Toast.makeText(this, "地図を開けるアプリがありません", Toast.LENGTH_SHORT).show()
    }
}
