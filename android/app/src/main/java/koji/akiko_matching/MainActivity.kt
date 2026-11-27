package koji.akiko_matching

import android.Manifest
import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import com.google.firebase.auth.FirebaseAuth
import koji.akiko_matching.data.AppStore
import koji.akiko_matching.data.LocalStore
import koji.akiko_matching.data.ProfileImageStore
import koji.akiko_matching.model.AppAppearance
import koji.akiko_matching.model.ChatThread
import koji.akiko_matching.model.ChatThreadKind
import koji.akiko_matching.notify.Notifier
import koji.akiko_matching.ui.screens.AuthView
import koji.akiko_matching.ui.screens.EmailVerificationView
import koji.akiko_matching.ui.screens.MainTabView
import koji.akiko_matching.ui.screens.OnboardingView
import koji.akiko_matching.ui.theme.DarkPalette
import koji.akiko_matching.ui.theme.LightPalette
import koji.akiko_matching.ui.theme.LocalPalette
import koji.akiko_matching.ui.theme.NeuTheme
import org.maplibre.android.MapLibre
import java.util.Date

class AkikoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.USE_EMULATOR) {
            // adb reverse tcp:9099 tcp:9099 / tcp:8080 tcp:8080 で Mac 上のエミュレータに接続
            com.google.firebase.auth.FirebaseAuth.getInstance().useEmulator("127.0.0.1", 9099)
            com.google.firebase.firestore.FirebaseFirestore.getInstance().useEmulator("127.0.0.1", 8080)
        }
        LocalStore.init(this)
        ProfileImageStore.init(this)
        Notifier.init(this)
        MapLibre.getInstance(this)
        AppStore.load()
    }
}

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // アプリ起動時に通知許可をリクエスト（iOS 版と同じ）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        handleNotificationIntent(intent)

        setContent {
            val dark = AppStore.appAppearance == AppAppearance.DARK
            val palette = if (dark) DarkPalette else LightPalette
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
                    navigationBarStyle = if (dark) SystemBarStyle.dark(palette.surface.toArgb())
                    else SystemBarStyle.light(palette.surface.toArgb(), palette.surface.toArgb())
                )
            }
            NeuTheme(dark) {
                Box(Modifier.fillMaxSize().background(LocalPalette.current.base)) {
                    ContentView()
                    // シート（.sheet / .fullScreenCover）は同じウィンドウ内の最前面に描画する
                    koji.akiko_matching.ui.components.SheetHost()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    /** 通知タップで対象チャットへ遷移 */
    private fun handleNotificationIntent(intent: Intent?) {
        val threadId = intent?.getStringExtra(Notifier.EXTRA_THREAD_ID) ?: return
        intent.removeExtra(Notifier.EXTRA_THREAD_ID)
        AppStore.activeChatThread = AppStore.chatThreads.firstOrNull { it.id == threadId } ?: ChatThread(
            id = threadId,
            kind = ChatThreadKind.GROUP,
            openChatSlot = null,
            eventId = null,
            participantIDs = emptyList(),
            partnerMemberId = null,
            partnerName = "",
            partnerDepartment = "",
            partnerProfileImageFilename = null,
            subtitle = "",
            messages = emptyList(),
            createdAt = Date()
        )
        // チャットタブに切り替え
        AppStore.selectedTab = 3
    }
}

private enum class RootScreen { AUTH, VERIFY, ONBOARDING, MAIN }

@Composable
private fun ContentView() {
    var isAuthenticated by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }
    var isEmailVerified by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser?.isEmailVerified ?: false) }

    DisposableEffect(Unit) {
        val auth = FirebaseAuth.getInstance()
        val listener = FirebaseAuth.AuthStateListener { a ->
            val user = a.currentUser
            isAuthenticated = user != null
            isEmailVerified = user?.isEmailVerified ?: false
            if (user != null && user.isEmailVerified) {
                user.getIdToken(true).addOnCompleteListener { AppStore.setupFirestore() }
            } else if (user == null) {
                AppStore.stopFirestore()
            }
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val screen = when {
        !isAuthenticated -> RootScreen.AUTH
        !isEmailVerified -> RootScreen.VERIFY
        !AppStore.hasCompletedOnboarding -> RootScreen.ONBOARDING
        else -> RootScreen.MAIN
    }

    AnimatedContent(screen, transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }, label = "root") { s ->
        when (s) {
            RootScreen.AUTH -> AuthView()
            RootScreen.VERIFY -> EmailVerificationView(onVerified = {
                isEmailVerified = true
                AppStore.setupFirestore()
            })
            RootScreen.ONBOARDING -> OnboardingView()
            RootScreen.MAIN -> MainTabView()
        }
    }
}
