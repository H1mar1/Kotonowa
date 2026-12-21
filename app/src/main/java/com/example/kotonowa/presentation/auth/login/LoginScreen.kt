package com.example.kotonowa.presentation.auth.login

import androidx.compose.ui.text.font.FontWeight
import com.example.kotonowa.presentation.auth.OrDivider
import androidx.compose.foundation.layout.Row
import com.example.kotonowa.presentation.auth.AuthPrimaryButton
import com.example.kotonowa.presentation.auth.AuthErrorText
import com.example.kotonowa.presentation.auth.PasswordField
import com.example.kotonowa.presentation.auth.EmailField
import com.example.kotonowa.presentation.auth.AuthHeader
import androidx.compose.foundation.layout.systemBarsPadding
import android.app.Activity
import com.example.kotonowa.R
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.kotonowa.ui.theme.KotonowaTheme
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

/**
 * ログイン画面。
 *
 * ViewModel から状態を受け取り、ユーザーの操作を ViewModel に伝えるだけの役割。
 * 実際の見た目は [LoginContent] が描く（ViewModel を持たないので Preview で確認できる）。
 *
 * @param onNavigateToPasswordReset 「パスワードリセット画面へ」を押したときに呼ばれる呼び鈴。
 */
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToSignUp: () -> Unit,
    onNavigateToPasswordReset: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as Activity
    val scope = rememberCoroutineScope()

    // stringResource は @Composable なので、ラムダの中では呼べない。ここで先に取り出しておく
    val webClientId = stringResource(R.string.default_web_client_id)

    // ログインが成功した瞬間に一度だけ画面遷移を呼ぶ
    LaunchedEffect(uiState.isLoginSuccess) {
        if (uiState.isLoginSuccess) onLoginSuccess()
    }

    LoginContent(
        uiState = uiState,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        onLoginClick = viewModel::login,
        onNavigateToSignUp = onNavigateToSignUp,
        onNavigateToPasswordReset = onNavigateToPasswordReset,
        onGoogleLoginClick = {
            scope.launch {
                try {
                    //「Googleアカウントを1つ選ばせてください」という注文書
                    val googleOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(webClientId)
                        .build()

                    //注文書を封筒に入れる
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleOption)
                        .build()

                    //資格情報の担当者を呼び出す
                    val credentialManager = CredentialManager.create(context)

                    //封筒を渡して、ユーザーが選ぶまで待つ
                    val result = credentialManager.getCredential(
                        context = activity,

                        request = request,
                    )

                    //選ばれたアカウントの情報を取り出す
                    val credential = result.credential

                    //それが「GoogleのIDトークン」かどうか確かめる
                    if (credential is CustomCredential &&
                        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                    ) {
                        val googleIdTokenCredential =
                            GoogleIdTokenCredential.createFrom(credential.data)
                        viewModel.loginWithGoogle(googleIdTokenCredential.idToken)
                    } else {
                        viewModel.onGoogleSignInError("Googleのアカウント情報を取得できませんでした")
                    }
                } catch (e: GetCredentialCancellationException) {
                    //ユーザーが自分で閉じただけなので、エラーは出さない
                } catch (e: NoCredentialException) {
                    viewModel.onGoogleSignInError("この端末にGoogleアカウントが登録されていません")
                } catch (e: GetCredentialException) {
                    viewModel.onGoogleSignInError("Googleログインに失敗しました（${e.type}）")
                }
            }
        },
        // TODO(63-A-2) 時計の帯・ナビゲーションの帯の分だけ余白を空ける。誰の：画面の外から受け取った modifier の ／ 何をする：systemBarsPadding()（grammar §3-(177)）
        modifier = modifier.systemBarsPadding(),
    )
}

@Composable
private fun LoginContent(
    uiState: LoginUiState,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisibility: () -> Unit,
    onNavigateToSignUp: () -> Unit,
    onLoginClick: () -> Unit,
    onGoogleLoginClick: () -> Unit,
    onNavigateToPasswordReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Step 75：看板・絵つきの入力欄・大きなボタン・「または」・Google・新規登録の順（Claude）
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AuthHeader(subtitle = "予定もタスクも、みんなで。")

        Spacer(Modifier.height(40.dp))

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
            // キーボードの「完了」でもログインを始める（押せる状態のときだけ）
            onDone = { if (uiState.canSubmit) onLoginClick() },
        )

        AuthErrorText(uiState.errorMessage)

        // パスワードを忘れた方は右寄せの小さなリンク
        TextButton(
            onClick = onNavigateToPasswordReset,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text("パスワードを忘れた方", style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(8.dp))

        AuthPrimaryButton(
            text = "ログイン",
            onClick = onLoginClick,
            enabled = uiState.canSubmit,
            isLoading = uiState.isLoading,
        )

        OrDivider(modifier = Modifier.padding(vertical = 20.dp))

        OutlinedButton(
            onClick = onGoogleLoginClick,
            enabled = !uiState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text("G", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("Googleでログイン", modifier = Modifier.padding(start = 12.dp))
        }

        Spacer(Modifier.height(24.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "はじめての方は",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onNavigateToSignUp) { Text("新規登録") }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginContentPreview() {
    KotonowaTheme {
        LoginContent(
            uiState = LoginUiState(email = "kotonowa@example.com", password = "password"),
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onLoginClick = {},
            onNavigateToSignUp = {},
            onNavigateToPasswordReset = {},
            onGoogleLoginClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginContentErrorPreview() {
    KotonowaTheme {
        LoginContent(
            uiState = LoginUiState(
                email = "kotonowa@example.com",
                password = "wrong",
                errorMessage = "メールアドレスまたはパスワードが正しくありません",
            ),
            onEmailChange = {},
            onPasswordChange = {},
            onTogglePasswordVisibility = {},
            onLoginClick = {},
            onNavigateToSignUp = {},
            onNavigateToPasswordReset = {},
            onGoogleLoginClick = {},
        )
    }
}
