package com.example.kotonowa.presentation.auth.signup

/**
 * サインアップ画面の「今の状態」をまとめて表したもの。
 *
 * お手本は presentation/auth/login/LoginUiState.kt。
 * ほとんど同じだが、パスワード確認欄(passwordConfirm)が増えているのが違い。
 */
data class SignUpUiState(
    val email: String = "",
    val password: String = "",
    val passwordConfirm: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSignUpSuccess: Boolean = false,
) {
    /**
     * 確認欄に何か打ったのに、上のパスワードと違うか（Step 78）。
     * 確認欄が空のうちは「違う」と言わない（打ち始める前から赤くなると驚くため）。
     */
    val isPasswordMismatch: Boolean
        get() = passwordConfirm.isNotEmpty() && password != passwordConfirm

    /** サインアップボタンを押せる状態かどうか。 */
    val canSubmit: Boolean
        get() = email.isNotBlank() && password.isNotBlank() && password == passwordConfirm && !isLoading
}
