package com.example.kotonowa.presentation.settings

import com.example.kotonowa.presentation.common.SettingsDivider
import com.example.kotonowa.presentation.common.SettingsRow
import com.example.kotonowa.presentation.common.SettingsSection
import com.example.kotonowa.presentation.common.BackIconButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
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
    val themeColor by viewModel.themeColor.collectAsStateWithLifecycle()
    SettingsContent(
        user = profile ?: viewModel.user,
        themeColorLabel = themeColor.label,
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
    themeColorLabel: String,
    onNavigateBack: () -> Unit,
    onLogoutClick: () -> Unit,
    onNotificationSettingsClick: () -> Unit,
    onThemeColorClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Step 74：ログアウトの前に確認の小窓を挟む（押し間違いですぐ外に出ないように）。開いているかは画面の中だけの状態
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("設定") },
                navigationIcon = { BackIconButton(onClick = onNavigateBack) },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            // --- プロフィール（Step 58。押すとプロフィール画面へ） ---
            SettingsSection(title = "プロフィール") {
                SettingsRow(
                    label = user?.displayName ?: "（表示名なし）",
                    supporting = user?.email ?: "メールアドレス不明",
                    onClick = onProfileClick,
                    leading = {
                        AvatarIcon(
                            photo = user?.photoUrl,
                            emoji = user?.iconEmoji,
                            color = user?.iconColor,
                            name = user?.displayName ?: user?.email,
                            size = 48.dp,
                        )
                    },
                )
            }

            // --- アプリの設定（通知設定は Step 45、テーマの色は Step 70） ---
            SettingsSection(title = "アプリ") {
                SettingsRow(
                    label = "通知設定",
                    icon = Icons.Outlined.Notifications,
                    // TODO(45-C-2) 押されたら：引数でもらった呼び鈴 onNotificationSettingsClick を渡す（渡すので () は付けない）
                    onClick = onNotificationSettingsClick,
                )
                SettingsDivider()
                SettingsRow(
                    label = "テーマの色",
                    icon = Icons.Outlined.Palette,
                    value = themeColorLabel,
                    onClick = onThemeColorClick,
                )
            }

            // --- ログアウト（赤。確認してから呼び鈴を鳴らす。行き先は NavHost が決める） ---
            SettingsSection(modifier = Modifier.padding(top = 16.dp)) {
                SettingsRow(
                    label = "ログアウト",
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    color = MaterialTheme.colorScheme.error,
                    onClick = { showLogoutConfirm = true },
                    trailing = {},
                )
            }
        }
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("ログアウトしますか？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirm = false
                        onLogoutClick()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("ログアウト") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) { Text("やめる") }
            },
        )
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
            themeColorLabel = "さくら",
            onNavigateBack = {},
            onLogoutClick = {},
            onNotificationSettingsClick = {},
            onThemeColorClick = {},
            onProfileClick = {},
        )
    }
}
