package com.example.kotonowa.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** 絵文字アイコンの候補（Step 58。自分とグループで共通） */
val ICON_EMOJIS = listOf("😀", "🐱", "🐶", "🐻", "🐼", "🦊", "🐸", "🌸", "⭐", "🎵")

/**
 * アイコンの選び方の部品（Step 59 でプロフィール画面から切り出した。Claude が書いた）。
 * ［写真を選ぶ］と、絵文字の候補 10 個（5 個ずつ 2 段）を並べる。自分のプロフィールとグループの設定の両方で使う。
 *
 * @param showingPhoto 今、写真を出しているか。出しているときは、どの絵文字も選ばれていない見た目にする
 */
@Composable
fun IconPicker(
    selectedEmoji: String?,
    showingPhoto: Boolean,
    onPickPhoto: () -> Unit,
    onEmojiSelect: (String) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedButton(onClick = onPickPhoto) { Text("写真を選ぶ") }
        Spacer(Modifier.height(16.dp))
        Text("または絵文字", style = MaterialTheme.typography.titleSmall, modifier = Modifier.fillMaxWidth())
        ICON_EMOJIS.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { emoji ->
                    FilterChip(
                        selected = !showingPhoto && selectedEmoji == emoji,
                        onClick = { onEmojiSelect(emoji) },
                        label = { Text(emoji) },
                    )
                }
            }
        }
    }
}
