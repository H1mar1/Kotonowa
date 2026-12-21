package com.example.kotonowa.presentation.auth.passwordreset

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Row
import com.example.kotonowa.presentation.auth.AuthPrimaryButton
import com.example.kotonowa.presentation.auth.AuthErrorText
import com.example.kotonowa.presentation.auth.PasswordField
import com.example.kotonowa.presentation.auth.EmailField
import com.example.kotonowa.presentation.auth.AuthHeader
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.ui.theme.KotonowaTheme

/**
 * パスワードリセット画面。
 *
 * お手本は presentation/auth/signup/SignUpScreen.kt。
 * ただし成功しても画面は移動しないので、LaunchedEffect は要らない。
 *
 * @param onNavigateBack 「ログイン画面に戻る」を押したときに呼ばれる呼び鈴。
 */
@Composable
fun PasswordResetScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PasswordResetViewModel = hiltViewModel(),
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    PasswordResetContent(
        uiState = uiState,
        onEmailChange = viewModel::onEmailChange,
        onSendClick = viewModel::sendResetEmail,
        onNavigateBack = onNavigateBack,
        // TODO(63-A-2) LoginScreen の 63-A-2 と同じ 1 語
        modifier = modifier.systemBarsPadding(),
    )
}

@Composable
private fun PasswordResetContent(
    uiState: PasswordResetUiState,
    onEmailChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Step 75：ログイン画面と同じ形。送ったら「メールを送りました」の案内に切り替える（Claude）
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (!uiState.isEmailSent) {
                AuthHeader(subtitle = "パスワードの再設定", iconSize = 64.dp)

                Spacer(Modifier.height(16.dp))

                Text(
                    "登録したメールアドレスに、新しいパスワードを決めるためのリンクを送ります",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(24.dp))

                EmailField(
                    value = uiState.email,
                    onValueChange = onEmailChange,
                    enabled = !uiState.isLoading,
                    isError = uiState.errorMessage != null,
                    imeAction = ImeAction.Done,
                    onDone = { if (uiState.canSubmit) onSendClick() },
                )

                AuthErrorText(uiState.errorMessage)

                Spacer(Modifier.height(24.dp))

                AuthPrimaryButton(
                    text = "送信",
                    onClick = onSendClick,
                    enabled = uiState.canSubmit,
                    isLoading = uiState.isLoading,
                )
            } else {
                // 送ったあと：大きな ✉ と案内。入力欄は隠す
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                ) {
                    Icon(
                        Icons.Outlined.MarkEmailRead,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(48.dp),
                    )
                }

                Spacer(Modifier.height(24.dp))

                Text("メールを送りました", style = MaterialTheme.typography.headlineSmall)

                Spacer(Modifier.height(12.dp))

                Text(
                    "${uiState.email} に再設定用のリンクを送りました。\nメールのリンクから新しいパスワードを決めてください。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(32.dp))

                AuthPrimaryButton(
                    text = "ログイン画面に戻る",
                    onClick = onNavigateBack,
                    enabled = true,
                    isLoading = false,
                )

                AuthErrorText(uiState.errorMessage)

                TextButton(
                    onClick = onSendClick,
                    enabled = uiState.canSubmit,
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(if (uiState.isLoading) "送信中…" else "届かないときはもう一度送る")
                }
            }

            if (!uiState.isEmailSent) {
                Spacer(Modifier.height(24.dp))
                TextButton(onClick = onNavigateBack) { Text("ログイン画面に戻る") }
            }
        }

        IconButton(onClick = onNavigateBack, modifier = Modifier.padding(4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PasswordResetContentPreview() {
    KotonowaTheme {
        // TODO: PasswordResetContent(...) を呼ぶ
        //  uiState には PasswordResetUiState(email = "kotonowa@example.com") など、
        //  確認したい状態を直接書く。呼び鈴はすべて {} でよい

        PasswordResetContent(
            uiState = PasswordResetUiState(
                email = "kotonowa@example.com",
            ),
            onEmailChange = {},
            onSendClick = {},
            onNavigateBack = {},
        )
    }
}

@Preview(showBackground = true, name = "送ったあと")
@Composable
private fun PasswordResetSentPreview() {
    KotonowaTheme {
        PasswordResetContent(
            uiState = PasswordResetUiState(email = "kotonowa@example.com", isEmailSent = true),
            onEmailChange = {},
            onSendClick = {},
            onNavigateBack = {},
        )
    }
}
