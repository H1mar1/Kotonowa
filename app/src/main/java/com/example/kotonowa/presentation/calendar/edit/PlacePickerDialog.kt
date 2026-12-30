package com.example.kotonowa.presentation.calendar.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState

/** 点がまだ無いときに地図の真ん中にする場所（東京駅）と、そのときの寄り具合（大きいほど近い） */
private val DEFAULT_CENTER = LatLng(35.681, 139.767)
private const val DEFAULT_ZOOM = 11f
private const val POINT_ZOOM = 16f

/**
 * Step 81-D-3：「地図で選ぶ」画面。作成画面の上に、画面いっぱいの小窓（Dialog）として開く。
 *
 * 別の画面（NavHost の行き先）にしなかったのは、選んだ結果を作成画面へ持って帰る配管が要らないから。
 * 小窓なら、選んでいる途中のピン（pickerLatitude / pickerLongitude）も、作成画面と同じ頭脳（ScheduleEditViewModel）が持てる。
 *
 * 状態は持たない（Step 17 の入力部品と同じ。grammar §3-(76)）。ピンの位置は引数でもらい、押された所は呼び鈴で返すだけ。
 *
 * @param latitude / longitude 今のピン。まだ押していなければ null（ピンを出さない）
 * @param onPointChange 地図が押された。押された所の緯度・経度を頭脳へ
 * @param onConfirm ［この場所にする］
 * @param onDismiss × ／ 端末の「戻る」
 */
@Composable
fun PlacePickerDialog(
    latitude: Double?,
    longitude: Double?,
    onPointChange: (Double, Double) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    // ピン（あれば）。LatLng は Google の地図の部品が使う「緯度・経度の組」の〔型〕
    val pin = if (latitude != null && longitude != null) LatLng(latitude, longitude) else null

    // 地図のカメラ（どこを・どれだけ寄って映すか）。開いた瞬間だけ決める：ピンがあればそこへ寄り、無ければ東京駅を広めに（grammar §3-(190)）
    val cameraPositionState = rememberCameraPositionState {
        position = if (pin != null) CameraPosition.fromLatLngZoom(pin, POINT_ZOOM)
        else CameraPosition.fromLatLngZoom(DEFAULT_CENTER, DEFAULT_ZOOM)
    }

    Dialog(
        onDismissRequest = onDismiss,
        // 既定の小窓は画面の幅いっぱいにならないので、その決まりを外して画面全体を使う
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                // 上のバー：× と題名
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "閉じる") }
                    Text("地図で選ぶ", style = MaterialTheme.typography.titleLarge)
                }

                GoogleMap(
                    modifier = Modifier.fillMaxWidth().weight(1f),   // 上のバーと下のボタンの残り全部（§3-(96)）
                    cameraPositionState = cameraPositionState,
                    // TODO(81-D-3-f) 地図が押されたら：押された所（latLng。〔型〕は LatLng）の緯度・経度を、〔呼び鈴〕onPointChange で頭脳へ渡す
                    //   誰の：〔箱〕latLng の latitude と longitude を ／ 何をする：onPointChange( , ) に 2 つ並べて鳴らす
                    //   お手本：Step 21 の onCheckedChange = { onToggleCompleted(item) }（{ } の中で、受け取ったものから呼び鈴を鳴らす。§1-(78) の②）
                    onMapClick = { latLng -> onPointChange(latLng.latitude, latLng.longitude) },
                ) {
                    // ピンは、押したあとだけ出す（Claude）。位置が変わるたびに動かすので rememberUpdatedMarkerState
                    if (pin != null) {
                        Marker(state = rememberUpdatedMarkerState(position = pin), title = "ここ")
                    }
                }

                // 下：案内とボタン
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        text = if (pin == null) "地図を押して、場所を選んでください" else "ピンの場所でよければ［この場所にする］",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onConfirm,
                        enabled = pin != null,   // ピンがまだ無いうちは押せない
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    ) {
                        Text("この場所にする")
                    }
                }
            }
        }
    }
}
