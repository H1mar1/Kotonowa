package com.example.kotonowa.presentation.settings

import com.example.kotonowa.presentation.common.AvatarIcon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.kotonowa.domain.model.User
import com.example.kotonowa.ui.theme.KotonowaTheme

/**
 * 設定画面。
 *
 * ViewModel から情報を受け取り、操作（ログアウト・戻る）を伝えるだけの役割。
 * 見た目は [SettingsContent] が描く（ViewModel を持たないので Preview で確認できる）。
 *
 * @param onNavigateBack 「戻る」を押したときに鳴らす呼び鈴
 * @param onLoggedOut ログアウトが済んだときに鳴らす呼び鈴。ログイン画面へ戻るのに使う
 * @param onNotificationSettingsClick 「通知設定」を押したときに鳴らす呼び鈴（Step 45）
 * @param onThemeColorClick 「テーマの色」を押したときに鳴らす呼び鈴（Step 70）
 */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onLoggedOut: () -> Unit,
    onNotificationSettingsClick: () -> Unit,
    onThemeColorClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    // Step 58：名刺を見張る。名刺がまだ読めていない間は、ログインの通行証の情報（viewModel.user）で出す
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    SettingsContent(
        user = profile ?: viewModel.user,
        // TODO(58-D-4) プロフィールの行が押されたら：この画面の呼び鈴 onProfileClick をそのまま渡す（すぐ下の onNotificationSettingsClick と同じ形）
        onProfileClick = onProfileClick,
        onNavigateBack = onNavigateBack,
        // Step 41：ログアウトは通信するようになったので、「終わったら onLoggedOut を鳴らして」と頼む形に変えた
        // TODO(41-D-3) 誰の：頭脳の logout を ／ 何を渡す：終わりの合図として、この画面の呼び鈴 onLoggedOut
        //   呼び鈴を「渡す」ので () は付けない（35-E の onClick = onInvite と同じ）
        onLogoutClick = { viewModel.logout(onDone = onLoggedOut) },
        // 頭脳を通さない（画面を移るだけで、覚えることが無い）ので、呼び鈴をそのまま見た目係へ渡す
        onNotificationSettingsClick = onNotificationSettingsClick,
        onThemeColorClick = onThemeColorClick,
        modifier = modifier,
    )
}

/**
 * 設定画面の見た目。ViewModel を受け取らず、必要なものを引数でもらうだけ。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsContent(
    user: User?,
    onNavigateBack: () -> Unit,
    onLogoutClick: () -> Unit,
    onNotificationSettingsClick: () -> Unit,
    onThemeColorClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,

) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("設定") },
                navigationIcon = {
                    TextButton(onClick = onNavigateBack) {
                        Text("戻る")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
        ) {

            // --- プロフィール ---
            Text("プロフィール", style = MaterialTheme.typography.titleMedium)

            // Step 58：アイコン・名前・メールの行。押すとプロフィール画面へ（Claude が書いた）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onProfileClick)
                    .padding(vertical = 8.dp),
            ) {
                AvatarIcon(
                    photo = user?.photoUrl,
                    emoji = user?.iconEmoji,
                    color = user?.iconColor,
                    name = user?.displayName ?: user?.email,
                    size = 56.dp,
                )
                Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(user?.displayName ?: "（表示名なし）", style = MaterialTheme.typography.titleMedium)
                    Text(user?.email ?: "メールアドレス不明", style = MaterialTheme.typography.bodySmall)
                }
                Text("›")
            }

            // --- 通知設定（Step 45 で押せるようにした） ---
            // Step 25 では enabled = false ＋「準備中」で置いていた行。行き先ができたので繋ぐ
            TextButton(
                // TODO(45-C-2) 押されたら：引数でもらった呼び鈴 onNotificationSettingsClick を渡す（渡すので () は付けない）
                onClick = onNotificationSettingsClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("通知設定", modifier = Modifier.weight(1f))
                Text("›")
            }

            // --- テーマの色（Step 70） ---
            TextButton(
                onClick = onThemeColorClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("テーマの色", modifier = Modifier.weight(1f))
                Text("›")
            }

            // --- ログアウト ---
            // ★7 押されたら引数で受け取った呼び鈴を鳴らすだけ（行き先は NavHost が決める）
            TextButton(onClick = onLogoutClick) {
                Text("ログアウト")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsContentPreview() {
    KotonowaTheme {
        SettingsContent(
            user = User(
                uid = "1",
                email = "you@example.com",
                displayName = "ことのわ太郎",
                photoUrl = null,
            ),
            onNavigateBack = {},
            onLogoutClick = {},
            onNotificationSettingsClick = {},
            onThemeColorClick = {},
            onProfileClick = {},
        )
    }
}
