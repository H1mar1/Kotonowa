package com.example.kotonowa.presentation.calendar.detail

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.kotonowa.domain.model.Place
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState

/**
 * Step 81-E：詳細画面の小さな地図（Claude が書いた）。81-D-3 の「地図で選ぶ」の GoogleMap の小さい版（grammar §3-(190)）。
 *
 * 指で動かしたり拡大したりはさせない（詳細画面はスクロールするので、地図が指を横取りすると画面が動かせなくなる）。
 * 押されたら onClick を鳴らすだけ。行き先（Google マップを開く）は呼ぶ側が決める（Step 17 の「呼び鈴だけ持たせる」分担）。
 *
 * 点が無い場所では呼ばないこと（呼ぶ側で place.hasPoint を確かめる）。
 */
@Composable
fun PlaceMiniMap(
    place: Place,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 呼ぶ側で hasPoint を確かめているが、念のため点が無ければ何も描かない
    val latitude = place.latitude ?: return
    val longitude = place.longitude ?: return
    val point = LatLng(latitude, longitude)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(point, 15f)
    }
    // 編集して戻ってきたとき（Step 20 の購読で新しい場所が流れてくる）、カメラも新しい点へ動かす。点が変わったときだけ動く（§3 の LaunchedEffect）
    LaunchedEffect(point) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(point, 15f)
    }

    GoogleMap(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(12.dp)),
        cameraPositionState = cameraPositionState,
        // 動かす・拡大する・回すを全部止め、＋−のボタンも出さない
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            scrollGesturesEnabled = false,
            zoomGesturesEnabled = false,
            rotationGesturesEnabled = false,
            tiltGesturesEnabled = false,
            mapToolbarEnabled = false,
        ),
        onMapClick = { onClick() },
    ) {
        Marker(
            state = rememberUpdatedMarkerState(position = point),
            title = place.name,
            onClick = { onClick(); true },   // ピンを押しても Google マップへ（true ＝ 地図の部品の「吹き出しを出す」を止める）
        )
    }
}
