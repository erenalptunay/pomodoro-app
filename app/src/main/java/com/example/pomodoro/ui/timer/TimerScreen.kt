package com.example.pomodoro.ui.timer

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pomodoro.R
import com.example.pomodoro.timer.Phase
import com.example.pomodoro.timer.TimerState
import com.example.pomodoro.timer.TimerStatus
import com.example.pomodoro.ui.theme.FocusColor
import com.example.pomodoro.ui.theme.LongBreakColor
import com.example.pomodoro.ui.theme.PomodoroTheme
import com.example.pomodoro.ui.theme.ShortBreakColor

// ViewModel'deki state'i dinleyip arayüze aktaran ekran
@Composable
fun TimerScreen(
    modifier: Modifier = Modifier,
    viewModel: TimerViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TimerContent(
        state = state,
        onStartPause = viewModel::onStartPause,
        onReset = viewModel::onReset,
        onSkip = viewModel::onSkip,
        onSelectPhase = viewModel::onSelectPhase,
        modifier = modifier,
    )
}

// Sadece aldığı state ile çizilen ViewModel'den bağımsız timer arayüzü
@Composable
fun TimerContent(
    state: TimerState,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onSelectPhase: (Phase) -> Unit,
    modifier: Modifier = Modifier,
) {
    val phaseColor by animateColorAsState(state.phase.color(), label = "phaseColor")
    var pendingPhase by rememberSaveable { mutableStateOf<Phase?>(null) }

    // Oturum devam ederken başka moda basılırsa önce onay istenir
    val onPhaseClick: (Phase) -> Unit = { phase ->
        when {
            phase == state.phase -> Unit
            state.status == TimerStatus.IDLE -> onSelectPhase(phase)
            else -> pendingPhase = phase
        }
    }
    val ringModifier = Modifier
        .sizeIn(maxWidth = 300.dp, maxHeight = 300.dp)
        .aspectRatio(1f)

    // Ekran yatay ise halka solda kontroller sağda dizilir
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimerRing(state = state, color = phaseColor, modifier = ringModifier)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    PhaseSelector(selected = state.phase, color = phaseColor, onSelect = onPhaseClick)
                    CycleDots(state.completedFocusCount, state.longBreakInterval, phaseColor)
                    TimerControls(
                        isRunning = state.status == TimerStatus.RUNNING,
                        color = phaseColor,
                        onReset = onReset,
                        onStartPause = onStartPause,
                        onSkip = onSkip,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PhaseSelector(selected = state.phase, color = phaseColor, onSelect = onPhaseClick)
                Spacer(Modifier.weight(1f))
                TimerRing(
                    state = state,
                    color = phaseColor,
                    modifier = Modifier
                        .weight(4f, fill = false)
                        .then(ringModifier),
                )
                Spacer(Modifier.height(24.dp))
                CycleDots(state.completedFocusCount, state.longBreakInterval, phaseColor)
                Spacer(Modifier.weight(1f))
                TimerControls(
                    isRunning = state.status == TimerStatus.RUNNING,
                    color = phaseColor,
                    onReset = onReset,
                    onStartPause = onStartPause,
                    onSkip = onSkip,
                )
            }
        }
    }

    // Mod değişimini onaylatan diyalog
    pendingPhase?.let { phase ->
        AlertDialog(
            onDismissRequest = { pendingPhase = null },
            title = { Text(stringResource(R.string.switch_phase_title)) },
            text = { Text(stringResource(R.string.switch_phase_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onSelectPhase(phase)
                    pendingPhase = null
                }) { Text(stringResource(R.string.switch_phase_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingPhase = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

// Odak kısa mola ve uzun mola arasında seçim yapılan üst bar
@Composable
private fun PhaseSelector(
    selected: Phase,
    color: Color,
    onSelect: (Phase) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        Phase.entries.forEachIndexed { index, phase ->
            SegmentedButton(
                selected = phase == selected,
                onClick = { onSelect(phase) },
                shape = SegmentedButtonDefaults.itemShape(index, Phase.entries.size),
                colors = SegmentedButtonDefaults.colors(activeContainerColor = color.copy(alpha = 0.2f)),
                icon = {},
            ) {
                Text(stringResource(phase.labelRes()), maxLines = 1)
            }
        }
    }
}

// Kalan süreyi gösteren halka ve ortasındaki süre yazısı
@Composable
private fun TimerRing(
    state: TimerState,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { state.remainingFraction },
            modifier = Modifier.fillMaxSize(),
            color = color,
            trackColor = color.copy(alpha = 0.15f),
            strokeWidth = 14.dp,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatTime(state.remainingMillis),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontFeatureSettings = "tnum",
                ),
            )
            Text(
                text = stringResource(state.phase.labelRes()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// Uzun molaya kadar tamamlanan odak sayısını noktalarla gösterir
@Composable
private fun CycleDots(completed: Int, total: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (index < completed) color else color.copy(alpha = 0.2f)),
            )
        }
    }
}

// Sıfırla başlat-duraklat ve atla butonları
@Composable
private fun TimerControls(
    isRunning: Boolean,
    color: Color,
    onReset: () -> Unit,
    onStartPause: () -> Unit,
    onSkip: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(32.dp),
    ) {
        IconButton(onClick = onReset) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_counter_clockwise),
                contentDescription = stringResource(R.string.timer_reset),
            )
        }
        FilledIconButton(
            onClick = onStartPause,
            modifier = Modifier.size(80.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = color,
                contentColor = Color.White,
            ),
        ) {
            Icon(
                painter = painterResource(if (isRunning) R.drawable.ic_pause_fill else R.drawable.ic_play_fill),
                contentDescription = stringResource(if (isRunning) R.string.timer_pause else R.string.timer_start),
                modifier = Modifier.size(36.dp),
            )
        }
        IconButton(onClick = onSkip) {
            Icon(
                painter = painterResource(R.drawable.ic_skip_forward),
                contentDescription = stringResource(R.string.timer_skip),
            )
        }
    }
}

// Milisaniyeyi yukarı yuvarlayıp dakika:saniye yazısına çevirir
private fun formatTime(millis: Long): String {
    val totalSeconds = (millis + 999) / 1000
    val minutes = (totalSeconds / 60).toString().padStart(2, '0')
    val seconds = (totalSeconds % 60).toString().padStart(2, '0')
    return "$minutes:$seconds"
}

// Fazın ekranda görünen adı
@StringRes
private fun Phase.labelRes(): Int = when (this) {
    Phase.FOCUS -> R.string.phase_focus
    Phase.SHORT_BREAK -> R.string.phase_short_break
    Phase.LONG_BREAK -> R.string.phase_long_break
}

// Fazın halka ve butonlarda kullanılan rengi
private fun Phase.color(): Color = when (this) {
    Phase.FOCUS -> FocusColor
    Phase.SHORT_BREAK -> ShortBreakColor
    Phase.LONG_BREAK -> LongBreakColor
}

// Android Studio önizlemesi için örnek bir çalışan odak state'i
@Preview(showBackground = true)
@Composable
private fun TimerContentPreview() {
    PomodoroTheme {
        TimerContent(
            state = TimerState(
                phase = Phase.FOCUS,
                status = TimerStatus.RUNNING,
                totalMillis = 25 * 60_000L,
                remainingMillis = 18 * 60_000L + 42_000L,
                completedFocusCount = 2,
                longBreakInterval = 4,
            ),
            onStartPause = {},
            onReset = {},
            onSkip = {},
            onSelectPhase = {},
        )
    }
}
