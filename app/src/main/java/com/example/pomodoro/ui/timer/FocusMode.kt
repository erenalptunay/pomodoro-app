package com.example.pomodoro.ui.timer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.pomodoro.R
import com.example.pomodoro.timer.TimerState
import com.example.pomodoro.timer.TimerStatus

// Tam ekran sadece kalan sürenin göründüğü mod
// Tek dokunuş durdurur ya da devam ettirir, çift dokunuş ya da geri tuşu çıkar
@Composable
fun FocusModeOverlay(
    state: TimerState,
    big: Boolean,
    onToggle: () -> Unit,
    onExit: () -> Unit,
) {
    Dialog(
        onDismissRequest = onExit,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        // Ekran açık kalır ve sistem çubukları gizlenir
        DisposableEffect(view) {
            val window = (view.parent as? DialogWindowProvider)?.window
            view.keepScreenOn = true
            window?.let {
                WindowCompat.setDecorFitsSystemWindows(it, false)
                WindowCompat.getInsetsController(it, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            onDispose { view.keepScreenOn = false }
        }

        val color = state.phase.color()
        val running = state.status == TimerStatus.RUNNING
        // Her dokunuşta ortada kısa bir durdur ya da başlat simgesi belirir
        var flashes by remember { mutableIntStateOf(0) }
        val flash = remember { Animatable(0f) }
        LaunchedEffect(flashes) {
            if (flashes == 0) return@LaunchedEffect
            flash.snapTo(1f)
            flash.animateTo(0f, tween(700))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            onToggle()
                            flashes++
                        },
                        onDoubleTap = { onExit() },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Göz yormayan ince ilerleme halkası
            Canvas(Modifier.size(320.dp)) {
                val stroke = 6.dp.toPx()
                val inset = stroke / 2
                val box = Size(size.width - stroke, size.height - stroke)
                drawArc(color.copy(alpha = .15f), 0f, 360f, false, Offset(inset, inset), box, style = Stroke(stroke))
                drawArc(color.copy(alpha = .8f), -90f, 360f * state.progress, false, Offset(inset, inset), box, style = Stroke(stroke, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    formatTime(state.remainingMillis),
                    color = Color.White.copy(alpha = if (running) .88f else .5f),
                    fontSize = if (big) 92.sp else 76.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1).sp,
                )
                Text(
                    stringResource(state.phase.labelRes()),
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
            Icon(
                painter = painterResource(if (running) R.drawable.ic_play_fill else R.drawable.ic_pause_fill),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(72.dp).alpha(flash.value * .7f),
            )
            Text(
                stringResource(R.string.focus_hint),
                color = Color.White.copy(alpha = .45f),
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp),
            )
        }
    }
}
