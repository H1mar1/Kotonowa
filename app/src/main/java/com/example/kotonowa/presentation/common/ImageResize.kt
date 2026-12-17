package com.example.kotonowa.presentation.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

/**
 * 端末の写真（[uri]）を読み、真ん中を正方形に切り抜いて [size] px に縮め、JPEG の中身にする（Step 58。Claude が書いた）。
 *
 * 写真をそのまま送ると数 MB になり、通信も倉庫の容量もかさむ。アイコンは小さく出すだけなので 256px で足りる。
 * 重い作業なので Dispatchers.IO（裏の作業場）で行う（grammar §2-(170)）。
 */
suspend fun loadSquareJpeg(context: Context, uri: Uri, size: Int = 256): ByteArray = withContext(Dispatchers.IO) {
    val original: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        // Android 9 以降：写真の向き（縦撮り・横撮り）も正しく直して読んでくれる。読む時点で小さめにしておく
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = size.toFloat() / minOf(info.size.width, info.size.height)
            if (scale < 1f) {
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
    } else {
        context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
            ?: throw IllegalStateException("写真を読めませんでした")
    }

    // 真ん中を正方形に切り抜く
    val side = minOf(original.width, original.height)
    val square = Bitmap.createBitmap(original, (original.width - side) / 2, (original.height - side) / 2, side, side)
    val scaled = if (side > size) Bitmap.createScaledBitmap(square, size, size, true) else square

    ByteArrayOutputStream().use { out ->
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        out.toByteArray()
    }
}
