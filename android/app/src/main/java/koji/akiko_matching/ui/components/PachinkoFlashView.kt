package koji.akiko_matching.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import koji.akiko_matching.ui.theme.IOSFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val flashColors = listOf(
    Color(0xFFFF3B30), Color(0xFF007AFF), Color(0xFF34C759), Color(0xFFAF52DE),
    Color(0xFFFF9500), Color(0xFFFF2D55), Color(0xFF32ADE6)
)

/** ゲリラ募集発見時の「激アツ!!! 確定」演出 */
@Composable
fun PachinkoFlashView(isShowing: Boolean, onFinished: () -> Unit, hideForToday: (() -> Unit)? = null) {
    if (!isShowing) return
    val context = LocalContext.current
    val flashOpacity = remember { Animatable(0f) }
    val textScale = remember { Animatable(0.1f) }
    var flashColor by remember { mutableStateOf(Color.Red) }
    var visible by remember { mutableStateOf(true) }

    val shake = rememberInfiniteTransition(label = "shake")
    val toggle by shake.animateFloat(
        0f, 1f, infiniteRepeatable(tween(50, easing = LinearEasing), RepeatMode.Reverse), label = "toggle"
    )
    val isAnimating = toggle > 0.5f
    val rotationAngle = if (isAnimating) 10f else -10f

    LaunchedEffect(Unit) {
        triggerHaptics(context)
        // 激しいフラッシュ（点滅）
        launch {
            repeat(20) {
                flashOpacity.animateTo(1f, tween(50, easing = LinearEasing))
                flashOpacity.animateTo(0f, tween(50, easing = LinearEasing))
            }
        }
        // 文字の強烈な飛び出し
        launch { textScale.animateTo(1.6f, spring(dampingRatio = 0.3f, stiffness = Spring.StiffnessMediumLow)) }
        // 虹色フラッシュ
        launch {
            while (true) {
                flashColor = flashColors.random()
                delay(80)
            }
        }
        // しばらくして消える
        delay(2500)
        visible = false
        onFinished()
    }

    if (!visible) return

    Box(Modifier.fillMaxSize()) {
        // フラッシュエフェクト
        Box(
            Modifier
                .fillMaxSize()
                .alpha(flashOpacity.value)
                .background(Brush.radialGradient(listOf(flashColor, Color.Yellow, Color.Black), radius = 2200f))
        )
        // ストロボ効果
        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = if (isAnimating) 0.8f else 0f)))

        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-10).dp)
        ) {
            Text(
                "激アツ!!!",
                style = TextStyle(
                    fontSize = 80.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    brush = Brush.verticalGradient(listOf(Color.Yellow, Color.White, Color.Yellow)),
                    shadow = Shadow(Color.Red, blurRadius = 40f)
                ),
                modifier = Modifier
                    .scale(textScale.value)
                    .rotate(rotationAngle)
                    .offset(x = if (isAnimating) (-15).dp else 15.dp, y = if (isAnimating) 15.dp else (-15).dp)
            )
            Text(
                "確定",
                style = TextStyle(
                    fontSize = 110.sp,
                    fontWeight = FontWeight.Black,
                    brush = Brush.linearGradient(listOf(Color(0xFFFF3B30), Color(0xFFFF2D55), Color(0xFFAF52DE))),
                    shadow = Shadow(Color.Yellow, blurRadius = 80f)
                ),
                modifier = Modifier
                    .scale(textScale.value * 1.2f)
                    .rotate(-rotationAngle)
                    .offset(x = if (isAnimating) 20.dp else (-20).dp, y = if (isAnimating) (-20).dp else 20.dp)
            )
            Text(
                "ゲリラ募集 発見！",
                style = IOSFont.TITLE.style(FontWeight.Black).copy(
                    color = Color.White,
                    shadow = Shadow(Color.Red, blurRadius = 30f)
                ),
                modifier = Modifier.padding(top = 40.dp).scale(textScale.value * 0.8f)
            )
        }

        if (hideForToday != null) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 50.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .iosClickable {
                        hideForToday()
                        visible = false
                        onFinished()
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                T("今日は一日表示しない", IOSFont.FOOTNOTE, Color.White, weight = FontWeight.Bold)
            }
        }
    }
}

/** 脳汁ハプティックフィードバック連打 */
private suspend fun triggerHaptics(context: Context) {
    val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    vibrator ?: return
    val timings = LongArray(62) { i -> if (i % 2 == 0) 50L else 30L }
    val amps = IntArray(62) { i -> if (i % 2 == 0) 0 else if (i % 4 == 1) 255 else 180 }
    try {
        vibrator.vibrate(VibrationEffect.createWaveform(timings, amps, -1))
        delay(1500)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
        } else {
            vibrator.vibrate(VibrationEffect.createOneShot(40, 255))
        }
    } catch (_: Exception) {
    }
}
