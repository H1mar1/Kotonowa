package com.example.kotonowa

import com.example.kotonowa.domain.model.Place
import com.example.kotonowa.presentation.common.googleMapsUrl
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Step 81-C：googleMapsUrl() が正しい URL を作るかを確かめるテスト（Claude が書いた）。
 * 端末もエミュレータも要らず、パソコンの上だけで動く。実行は ./gradlew test
 */
class GoogleMapsUrlTest {

    @Test
    fun 点がある場所は緯度と経度で開く() {
        val place = Place(name = "渋谷駅", latitude = 35.658, longitude = 139.701)
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=35.658,139.701",
            place.googleMapsUrl(),
        )
    }

    @Test
    fun 点が無い場所は名前で検索する() {
        val place = Place(name = "渋谷駅", latitude = null, longitude = null)
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=%E6%B8%8B%E8%B0%B7%E9%A7%85",
            place.googleMapsUrl(),
        )
    }

    @Test
    fun 片方しか無い場所も名前で検索する() {
        val place = Place(name = "Tokyo Tower", latitude = 35.658, longitude = null)
        assertEquals(
            "https://www.google.com/maps/search/?api=1&query=Tokyo+Tower",
            place.googleMapsUrl(),
        )
    }
}
