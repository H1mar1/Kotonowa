package com.example.kotonowa.domain.repository

import com.example.kotonowa.domain.model.Place

/**
 * Step 81：場所の文字と地図上の点を行き来する窓口（約束）。
 *
 * 実装は data/local/GeocoderPlaceSearchRepository（Android の Geocoder。無料）。
 * ViewModel は Geocoder を知らない（依存の向き presentation → domain ← data を保つ。Step 26 の ReminderScheduler と同じ形）。
 */
interface PlaceSearchRepository {

    /**
     * 文字（「渋谷駅」）から地図上の点を探す（81-D-2 の 🔍）。
     * 封筒（Result）が「探しに行けたか」、中身の ? が「見つかったか」（Step 28 の findUserByEmail と同じ考え方）。
     * 見つかったら、name は渡した文字のまま、latitude / longitude が入った Place を返す。
     */
    suspend fun findPoint(name: String): Result<Place?>

    /** 地図上の点から住所の文字を逆に引く（81-D-3 の「地図で選ぶ」）。見つからなければ null */
    suspend fun findName(latitude: Double, longitude: Double): Result<String?>
}
