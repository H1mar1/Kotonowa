package com.example.kotonowa.domain.model

/**
 * 予定の場所（Step 81）。
 *
 * 入れ方は 2 つ（要件定義書「予定の場所と地図」）。
 *  - 文字で入れる …… name だけが決まる。🔍 で地図上の点が見つかれば latitude / longitude も入る
 *  - 地図でピンを置く …… latitude / longitude が決まり、name には住所の文字を逆に引いて入れる
 *
 * 点（緯度・経度）が見つからない場所もあるので、latitude / longitude は「無し」でもよい。
 * そのときは詳細画面に地図を出さず、Google マップは name の文字で検索して開く。
 */
data class Place(
    //  name      … 場所の名前・住所の文字（「渋谷駅」「〇〇市△△1-2-3」）。場所があるなら必ずある
    //  latitude  … 緯度（いど。北へどれだけか。東京なら 35.68 くらい）。見つからなければ無し
    //  longitude … 経度（けいど。東へどれだけか。東京なら 139.76 くらい）。見つからなければ無し
    // TODO(81-B-1) 上の説明を見て、3 つの〔型〕を埋める
    //   文字は String、小数（35.68 のような点の付いた数）は Double（grammar §4-(186)）。「無しでもよい」ものには ? を付ける
    val name: String,
    val latitude: Double?,
    val longitude: Double?,
) {
    /** 点（緯度・経度）が両方そろっているか。詳細画面で地図を出すか・Google マップを点で開くかの判定に使う */
    val hasPoint: Boolean
        get() = latitude != null && longitude != null
}
