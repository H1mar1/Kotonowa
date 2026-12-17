package com.example.kotonowa.presentation.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import coil3.compose.AsyncImage

/**
 * 丸いアイコン（Step 58。Claude が書いた）。自分・相手・グループのどれにも使う。
 *
 * 出すものの順番：写真 → 絵文字 → 名前の頭文字（どれも無ければ「?」）。
 * 背景は [color]（"#4CAF50" の形）。無いか読めなければテーマの色。
 *
 * @param photo 写真。Storage の URL（文字）か、選んだばかりの写真の中身（ByteArray）。無ければ null。
 *              AsyncImage（Coil。grammar §3-(169)）はどちらも受け取れる
 */
@Composable
fun AvatarIcon(
    photo: Any?,
    emoji: String?,
    color: String?,
    name: String?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val background = color
        ?.let { runCatching { Color(it.toColorInt()) }.getOrNull() }
        ?: MaterialTheme.colorScheme.secondaryContainer

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        when {
            photo != null -> AsyncImage(
                model = photo,
                contentDescription = null,
                // 丸に合わせて真ん中を切り抜く（縦長・横長の写真でもゆがまない）
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            emoji != null -> Text(emoji, fontSize = (size.value * 0.5f).sp)
            else -> Text(
                text = name?.firstOrNull()?.uppercase() ?: "?",
                color = Color.White,
                fontSize = (size.value * 0.45f).sp,
            )
        }
    }
}

/** Preview や小さな表示で使う標準の大きさ */
val AVATAR_SIZE_SMALL = 40.dp
