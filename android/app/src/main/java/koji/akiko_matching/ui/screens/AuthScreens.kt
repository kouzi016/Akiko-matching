package koji.akiko_matching.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import com.google.firebase.auth.FirebaseAuth
import koji.akiko_matching.ui.components.ActivityIndicator
import koji.akiko_matching.ui.components.AlertButton
import koji.akiko_matching.ui.components.AlertRole
import koji.akiko_matching.ui.components.BarIconButton
import koji.akiko_matching.ui.components.IOSAlert
import koji.akiko_matching.ui.components.IOSScreen
import koji.akiko_matching.ui.components.LocalNavigator
import koji.akiko_matching.ui.components.NavStack
import koji.akiko_matching.ui.components.NeumorphicButton
import koji.akiko_matching.ui.components.NeumorphicSecureField
import koji.akiko_matching.ui.components.NeumorphicTextField
import koji.akiko_matching.ui.components.SFIcon
import koji.akiko_matching.ui.components.T
import koji.akiko_matching.ui.components.iosClickable
import koji.akiko_matching.ui.theme.IOSFont
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.Neu

private enum class AuthState { WELCOME, SELECTION, LOGIN, SIGNUP }

@Composable
fun AuthView() {
    var authState by remember { mutableStateOf(AuthState.WELCOME) }
    AnimatedContent(
        authState,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
        label = "auth"
    ) { state ->
        when (state) {
            AuthState.WELCOME -> WelcomeView { authState = AuthState.SELECTION }
            AuthState.SELECTION -> AuthSelectionView { authState = it }
            AuthState.LOGIN -> LoginView { authState = AuthState.SIGNUP }
            AuthState.SIGNUP -> SignUpView { authState = AuthState.LOGIN }
        }
    }
}

// MARK: - Welcome View

@Composable
private fun WelcomeView(onStart: () -> Unit) {
    val p = LocalPalette.current
    IOSScreen("", showsNavBar = false) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            Spacer(Modifier.weight(1f))
            SFIcon("calendar.badge.clock", 80f, Neu.accent, Modifier.padding(bottom = 16.dp))
            T(
                "空きコマッチングへ\nようこそ！", IOSFont.LARGE_TITLE, p.textPrimary,
                weight = FontWeight.Bold, align = TextAlign.Center, lineSpacing = 8f
            )
            T(
                "同じ空きコマの友達を見つけて\n充実したキャンパスライフを送りましょう",
                IOSFont.BODY, p.textSecondary, align = TextAlign.Center
            )
            Spacer(Modifier.weight(1f))
            NeumorphicButton("始める", Modifier.padding(bottom = 40.dp), action = onStart)
        }
    }
}

// MARK: - Auth Selection View

@Composable
private fun AuthSelectionView(onSelect: (AuthState) -> Unit) {
    val p = LocalPalette.current
    IOSScreen("", showsNavBar = false) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            Spacer(Modifier.weight(1f))
            T("どちらで始めますか？", IOSFont.TITLE2, p.textPrimary, weight = FontWeight.Bold)
            Column(Modifier.padding(horizontal = 32.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                NeumorphicButton("アカウントを新しく作成") { onSelect(AuthState.SIGNUP) }
                NeumorphicButton("ログイン", isProminent = false) { onSelect(AuthState.LOGIN) }
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

// MARK: - Login

@Composable
private fun LoginView(onShowSignUp: () -> Unit) {
    val p = LocalPalette.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun login() {
        val normalized = email.trim().lowercase()
        if (normalized.isEmpty() || password.isEmpty()) {
            errorMessage = "メールアドレスとパスワードを入力してください"
            return
        }
        isLoading = true
        FirebaseAuth.getInstance().signInWithEmailAndPassword(normalized, password)
            .addOnCompleteListener { task ->
                isLoading = false
                task.exception?.let { errorMessage = it.localizedMessage }
                // 成功時は認証状態の監視が反応し、未認証ならメール認証画面へ遷移する
            }
    }

    IOSScreen("", showsNavBar = false) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            T("ログイン", IOSFont.LARGE_TITLE, p.textPrimary, weight = FontWeight.Bold, modifier = Modifier.padding(top = 40.dp, bottom = 20.dp))
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NeumorphicTextField("メールアドレス", email, { email = it }, keyboardType = KeyboardType.Email)
                NeumorphicSecureField("パスワード", password) { password = it }
            }
            Spacer(Modifier.height(16.dp))
            if (isLoading) {
                ActivityIndicator(size = 30.dp, color = Neu.accent)
            } else {
                NeumorphicButton(
                    "ログイン", Modifier.padding(horizontal = 24.dp),
                    isDisabled = email.isEmpty() || password.isEmpty()
                ) { login() }
            }
            Text(
                "アカウントをお持ちでない方はこちら",
                style = IOSFont.CALLOUT.style(),
                color = Neu.accent,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.padding(top = 16.dp).iosClickable(onClick = onShowSignUp)
            )
        }
    }
    IOSAlert(errorMessage != null, "エラー", errorMessage ?: "不明なエラーが発生しました。") { errorMessage = null }
}

// MARK: - Sign Up

private const val UNIVERSITY_EMAIL_DOMAIN = "@hiroshima-u.ac.jp"

@Composable
private fun SignUpView(onShowLogin: () -> Unit) {
    val p = LocalPalette.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val normalizedEmail = email.trim().lowercase()
    val isUniversityEmail = normalizedEmail.endsWith(UNIVERSITY_EMAIL_DOMAIN)

    fun signUp(allowAnyDomain: Boolean = false) {
        if (!allowAnyDomain && !isUniversityEmail) {
            errorMessage = "広島大学のメールアドレス（$UNIVERSITY_EMAIL_DOMAIN）で登録してください"
            return
        }
        // パスワードの入力チェック (Firebase のデフォルト要件は6文字以上)
        if (password.length < 6) {
            errorMessage = "パスワードは6文字以上で入力してください"
            return
        }
        isLoading = true
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(normalizedEmail, password)
            .addOnCompleteListener { task ->
                isLoading = false
                val error = task.exception
                if (error != null) {
                    errorMessage = error.localizedMessage
                    return@addOnCompleteListener
                }
                // 確認メールを送信
                task.result?.user?.sendEmailVerification()?.addOnFailureListener {
                    errorMessage = "確認メールの送信に失敗しました: ${it.localizedMessage}"
                }
            }
    }

    IOSScreen("", showsNavBar = false) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            T("アカウント登録", IOSFont.LARGE_TITLE, p.textPrimary, weight = FontWeight.Bold, modifier = Modifier.padding(top = 40.dp, bottom = 20.dp))
            Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NeumorphicTextField("メールアドレス", email, { email = it }, keyboardType = KeyboardType.Email)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SFIcon(
                        if (isUniversityEmail) "checkmark.circle.fill" else "info.circle", 12f,
                        if (isUniversityEmail) Neu.accent else p.textSecondary
                    )
                    T("広島大学メール（$UNIVERSITY_EMAIL_DOMAIN）で登録してください", IOSFont.CAPTION, p.textSecondary, modifier = Modifier.weight(1f))
                }
                NeumorphicSecureField("パスワード (6文字以上)", password) { password = it }
            }
            Spacer(Modifier.height(16.dp))
            if (isLoading) {
                ActivityIndicator(size = 30.dp, color = Neu.accent)
            } else {
                NeumorphicButton(
                    "登録 (Sign Up)", Modifier.padding(horizontal = 24.dp),
                    isDisabled = email.isEmpty() || password.isEmpty()
                ) { signUp() }
                T(
                    "テスト用アカウント作成", IOSFont.CAPTION, p.textSecondary, weight = FontWeight.SemiBold,
                    modifier = Modifier
                        .iosClickable(email.isNotEmpty() && password.isNotEmpty()) { signUp(allowAnyDomain = true) }
                        .padding(top = 8.dp)
                )
            }
            Text(
                "既にアカウントをお持ちの方はこちら",
                style = IOSFont.CALLOUT.style(),
                color = Neu.accent,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.padding(top = 16.dp).iosClickable(onClick = onShowLogin)
            )
        }
    }
    IOSAlert(errorMessage != null, "エラー", errorMessage ?: "不明なエラーが発生しました。") { errorMessage = null }
}

// MARK: - メール認証

@Composable
fun EmailVerificationView(onVerified: () -> Unit) {
    NavStack {
        val p = LocalPalette.current
        val navigator = LocalNavigator.current
        var isChecking by remember { mutableStateOf(false) }
        var alertTitle by remember { mutableStateOf("お知らせ") }
        var alertMessage by remember { mutableStateOf<String?>(null) }

        fun showAlert(title: String, message: String) {
            alertTitle = title
            alertMessage = message
        }

        fun checkVerification(silently: Boolean) {
            val user = FirebaseAuth.getInstance().currentUser ?: return
            if (!silently) isChecking = true
            user.reload().addOnCompleteListener { task ->
                if (!silently) isChecking = false
                if (task.exception != null) {
                    if (!silently) showAlert("エラー", task.exception?.localizedMessage ?: "")
                    return@addOnCompleteListener
                }
                if (FirebaseAuth.getInstance().currentUser?.isEmailVerified == true) {
                    FirebaseAuth.getInstance().currentUser?.getIdToken(true)?.addOnCompleteListener { onVerified() }
                } else if (!silently) {
                    showAlert("未完了", "まだ認証が完了していません。メール内のリンクをタップしてください。")
                }
            }
        }

        fun resendEmail() {
            isChecking = true
            FirebaseAuth.getInstance().currentUser?.sendEmailVerification()?.addOnCompleteListener { task ->
                isChecking = false
                if (task.exception != null) {
                    showAlert("エラー", task.exception?.localizedMessage ?: "")
                } else {
                    showAlert("送信完了", "確認メールを再送信しました。迷惑メールフォルダもご確認ください。")
                }
            }
        }

        LaunchedEffect(Unit) { checkVerification(silently = true) }

        IOSScreen(
            "",
            trailing = {
                BarIconButton("gearshape", p.textSecondary) {
                    navigator?.push { AccountDeletionView() }
                }
            }
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(30.dp)
            ) {
                SFIcon("envelope.badge.fill", 80f, Neu.accent)
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    T("確認メールを送信しました", IOSFont.TITLE2, p.textPrimary, weight = FontWeight.Bold)
                    T(
                        "ご登録いただいたメールアドレスに確認用リンクを送信しました。\nメールを開き、リンクをタップして認証を完了してください。",
                        IOSFont.BODY, p.textSecondary, align = TextAlign.Center, modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                Column(
                    Modifier.padding(horizontal = 24.dp).padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    NeumorphicButton("認証を完了したか確認", systemImage = "arrow.clockwise", isDisabled = isChecking) {
                        checkVerification(silently = false)
                    }
                    NeumorphicButton("確認メールを再送信", systemImage = "paperplane", isProminent = false, isDisabled = isChecking) {
                        resendEmail()
                    }
                    T(
                        "別のアカウントで登録し直す", IOSFont.CALLOUT, p.systemRed,
                        modifier = Modifier.iosClickable { FirebaseAuth.getInstance().signOut() }.padding(top = 8.dp)
                    )
                }
                Box(Modifier.size(1.dp))
            }
        }
        IOSAlert(alertMessage != null, alertTitle, alertMessage ?: "エラーが発生しました") { alertMessage = null }
    }
}

@Suppress("unused")
private val keepRoles = listOf(AlertButton("OK", AlertRole.CANCEL))

@Suppress("unused")
private fun Modifier.full() = fillMaxWidth()
