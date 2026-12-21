package com.example.kotonowa.presentation.auth.signup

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.ui.theme.KotonowaTheme

/**
 * サインアップ（新規登録）画面。
 *
 * お手本は presentation/auth/login/LoginScreen.kt。
 * 役割はログイン画面とまったく同じで、
 *   - ViewModel から状態(uiState)を受け取って
 *   - ユーザーの操作を ViewModel に伝える
 * だけ。実際の見た目は [SignUpContent] が描く。
 *
 * @param onSignUpSuccess 登録に成功したときに呼ばれる。画面遷移は NavHost 側が担当する。
 * @param onNavigateToLogin 「すでにアカウントをお持ちの方」を押したときに呼ばれる。
 */
@Composable
fun SignUpScreen(
    onSignUpSuccess: () -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignUpViewModel = hiltViewModel(),
) {

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSignUpSuccess) {
        if (uiState.isSignUpSuccess) onSignUpSuccess()
    }

    SignUpContent(
        uiState = uiState,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onPasswordConfirmChange = viewModel::onPasswordConfirmChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onSignUpClick = viewModel::signUp,
        onNavigateToLogin = onNavigateToLogin,
        // TODO(63-A-2) LoginScreen の 63-A-2 と同じ 1 語
        modifier = modifier.systemBarsPadding(),
    )
}

@Composable
private fun SignUpContent(
    uiState: SignUpUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onPasswordConfirmChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onSignUpClick: () -> Unit,
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Step 75：ログイン画面と同じ形。上に「←」、小さめの看板、絵つきの入力欄 3 つ（Claude）
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AuthHeader(subtitle = "アカウントを作成", iconSize = 64.dp)

            Spacer(Modifier.height(32.dp))

            EmailField(
                value = uiState.email,
                onValueChange = onEmailChange,
                enabled = !uiState.isLoading,
                isError = uiState.errorMessage != null,
            )

            Spacer(Modifier.height(12.dp))

            PasswordField(
                value = uiState.password,
                onValueChange = onPasswordChange,
                isVisible = uiState.isPasswordVisible,
                onToggleVisibility = onTogglePasswordVisibility,
                enabled = !uiState.isLoading,
                isError = uiState.errorMessage != null,
                imeAction = ImeAction.Next,
            )

            Spacer(Modifier.height(12.dp))

            PasswordField(
                value = uiState.passwordConfirm,
                onValueChange = onPasswordConfirmChange,
                isVisible = uiState.isPasswordVisible,
                onToggleVisibility = onTogglePasswordVisibility,
                enabled = !uiState.isLoading,
                isError = uiState.errorMessage != null || uiState.isPasswordMismatch,
                label = "パスワード（もう一度）",
                onDone = { if (uiState.canSubmit) onSignUpClick() },
            )

            // 登録のエラーが先。無ければ、確認欄が違うときに理由を出す（［登録する］が押せない理由が分かるように）
            AuthErrorText(
                uiState.errorMessage
                    ?: if (uiState.isPasswordMismatch) "パスワードが一致しません" else null,
            )

            Spacer(Modifier.height(24.dp))

            AuthPrimaryButton(
                text = "登録する",
                onClick = onSignUpClick,
                enabled = uiState.canSubmit,
                isLoading = uiState.isLoading,
            )

            Spacer(Modifier.height(24.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "アカウントをお持ちの方は",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onNavigateToLogin) { Text("ログイン") }
            }
        }

        IconButton(onClick = onNavigateToLogin, modifier = Modifier.padding(4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SignUpContentPreview() {
    KotonowaTheme {
        SignUpContent(
            uiState = SignUpUiState(
                email = "kotonowa@exmple.com",
                password = "password",
                passwordConfirm = "password",
            ),
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onSignUpClick = {},
            onPasswordConfirmChange = {},
            onNavigateToLogin = {},
        )
    }
}
