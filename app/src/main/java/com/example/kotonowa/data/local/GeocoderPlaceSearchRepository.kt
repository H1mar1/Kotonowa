package com.example.kotonowa.data.local

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.kotonowa.domain.model.Place
import com.example.kotonowa.domain.repository.PlaceSearchRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Step 81：Android の Geocoder（ジオコーダー）で、場所の文字と地図上の点を行き来する係（Claude が書いた）。
 *
 * Geocoder は端末に入っている仕組みで、API キーも料金も要らない（裏で Google のサーバーに問い合わせるので、通信は要る）。
 * 日本語の住所で答えてほしいので Locale.JAPAN を渡す。
 *
 * Android 13（API 33）で使い方が変わった（grammar §2-(188)）。
 *  - 13 以上 … 「答えが出たら、この係に知らせて」と頼む形（GeocodeListener）。待っている間も画面は固まらない
 *  - 12 以下 … 答えが出るまで**その場で待つ**形（古い・非推奨）。画面の係（メインスレッド）で待つと画面が固まるので、
 *              withContext(Dispatchers.IO) で裏の係に任せる
 */
@Singleton
class GeocoderPlaceSearchRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : PlaceSearchRepository {

    private val geocoder by lazy { Geocoder(context, Locale.JAPAN) }

    override suspend fun findPoint(name: String): Result<Place?> = runGeocoder {
        val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocationName(name, 1, listenerOf(cont))
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(name, 1)?.firstOrNull()
            }
        }
        address?.let { Place(name = name, latitude = it.latitude, longitude = it.longitude) }
    }

    override suspend fun findName(latitude: Double, longitude: Double): Result<String?> = runGeocoder {
        val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(latitude, longitude, 1, listenerOf(cont))
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
        }
        address?.toShortName()
    }

    /** Android 13 以上の「答えが出たら知らせて」の係。答え（候補の並び）の先頭 1 つで、止まっていた suspend を再開する */
    private fun listenerOf(cont: kotlinx.coroutines.CancellableContinuation<Address?>) =
        object : Geocoder.GeocodeListener {
            override fun onGeocode(addresses: MutableList<Address>) {
                if (cont.isActive) cont.resume(addresses.firstOrNull())
            }

            override fun onError(errorMessage: String?) {
                if (cont.isActive) cont.resumeWithException(IOException(errorMessage ?: "Geocoder のエラー"))
            }
        }

    /**
     * 失敗を Result に包む。端末に Geocoder が無いときも失敗にする。
     * ⚠️ 取り止め（CancellationException）だけは包まずに投げ直す（Step 23 の ⚠️ と同じ。包むと「失敗しました」と出てしまう）
     */
    private suspend fun <T> runGeocoder(block: suspend () -> T): Result<T> = try {
        if (!Geocoder.isPresent()) throw IOException("この端末では場所を探せません")
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

/**
 * 住所を、入力欄に入れる短い文字にする。
 * getAddressLine(0) は「日本、〒150-0043 東京都渋谷区道玄坂２丁目…」のように長いので、先頭の「日本、」と郵便番号を外す。
 */
private fun Address.toShortName(): String? {
    val line = getAddressLine(0) ?: return featureName
    return line.removePrefix("日本、").replace(Regex("^〒\\d{3}-\\d{4}\\s*"), "").ifBlank { null }
}
