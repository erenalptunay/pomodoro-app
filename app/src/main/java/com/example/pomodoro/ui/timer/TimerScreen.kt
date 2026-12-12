package com.example.pomodoro.ui.timer

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pomodoro.R
import com.example.pomodoro.data.Task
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
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TimerViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val activeTask by viewModel.activeTask.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val starting by viewModel.starting.collectAsStateWithLifecycle()
    val armed by viewModel.armed.collectAsStateWithLifecycle()
    val cutToken by viewModel.cutToken.collectAsStateWithLifecycle()

    var showDurations by rememberSaveable { mutableStateOf(false) }
    var askFocus by rememberSaveable { mutableStateOf(false) }
    var focusMode by rememberSaveable { mutableStateOf(false) }
    if (askFocus) {
        AlertDialog(
            onDismissRequest = { askFocus = false },
            title = { Text(stringResource(R.string.focus_mode_title)) },
            text = { Text(stringResource(R.string.focus_mode_message)) },
            confirmButton = {
                TextButton(onClick = {
                    askFocus = false
                    focusMode = true
                    viewModel.playFocusIn()
                }) { Text(stringResource(R.string.focus_mode_go)) }
            },
            dismissButton = { TextButton(onClick = { askFocus = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (focusMode) {
        FocusModeOverlay(
            state = state,
            big = settings.bigTimer,
            onToggle = viewModel::onStartPause,
            onExit = {
                focusMode = false
                viewModel.playFocusOut()
            },
        )
    }
    if (showDurations) {
        TimerSettingsSheet(
            settings = settings,
            inSession = state.inSession,
            onFocus = viewModel::setFocus,
            onShort = viewModel::setShort,
            onLong = viewModel::setLong,
            onInterval = viewModel::setInterval,
            onAutoStart = viewModel::setAutoStart,
            onStepSounds = viewModel::setStepSounds,
            onResetDefaults = viewModel::resetDurations,
            onDismiss = { showDurations = false },
        )
    }

    // Her yeni başlangıçta bıçak ve kapak 1 saniyede oynar, meyve suyu biraz daha akar
    // Ekrana geri dönünce eski kesim yeniden oynamaz, yeni kesim ilk kareden başlar
    val cutClock = remember { Animatable(99f) }
    var playedToken by remember { mutableIntStateOf(cutToken) }
    LaunchedEffect(cutToken) {
        if (cutToken != playedToken) {
            val end = KNIFE_SECONDS + JUICE_SECONDS
            cutClock.snapTo(0f)
            playedToken = cutToken
            cutClock.animateTo(end, tween(durationMillis = (end * 1000).toInt(), easing = LinearEasing))
            cutClock.snapTo(99f)
        }
    }
    TimerContent(
        state = state,
        starting = starting,
        armed = armed,
        activeTask = activeTask,
        bigTimer = settings.bigTimer,
        onStartPause = viewModel::onStartPause,
        onReset = viewModel::onReset,
        onSkip = viewModel::onSkip,
        onSelectPhase = viewModel::onSelectPhase,
        onOpenTasks = onOpenTasks,
        modifier = modifier,
        soundOn = settings.soundOn,
        onToggleSound = viewModel::toggleSound,
        onOpenDurations = { showDurations = true },
        onOpenFocus = { askFocus = true },
        hero = { TomatoHero(state, it, cut = state.inSession || armed, cutClock = { if (cutToken != playedToken) 0f else cutClock.value }) },
    )
}

// Onay istenen işlemler
private enum class PendingAction { RESET, SKIP }

// Sadece aldığı state ile çizilen ViewModel'den bağımsız timer arayüzü
@Composable
fun TimerContent(
    state: TimerState,
    starting: Boolean = false,
    armed: Boolean = false,
    activeTask: Task?,
    bigTimer: Boolean,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkip: () -> Unit,
    onSelectPhase: (Phase) -> Unit,
    onOpenTasks: () -> Unit,
    modifier: Modifier = Modifier,
    soundOn: Boolean = true,
    onToggleSound: () -> Unit = {},
    onOpenDurations: () -> Unit = {},
    onOpenFocus: () -> Unit = {},
    hero: @Composable (Modifier) -> Unit = { TomatoHero(state, it) },
) {
    val phaseColor by animateColorAsState(state.phase.color(), label = "phaseColor")
    var pendingPhase by rememberSaveable { mutableStateOf<Phase?>(null) }
    var pendingAction by rememberSaveable { mutableStateOf<PendingAction?>(null) }

    // Oturum sürerken mod değişimi sıfırlama ve atlama önce onay ister
    val onPhaseClick: (Phase) -> Unit = { phase ->
        when {
            phase == state.phase -> Unit
            !state.inSession -> onSelectPhase(phase)
            else -> pendingPhase = phase
        }
    }
    val onResetClick = {
        when {
            state.inSession -> pendingAction = PendingAction.RESET
            armed -> onReset()
        }
    }
    val onSkipClick = { if (state.inSession) pendingAction = PendingAction.SKIP else onSkip() }

    // Kapağın uçacağı yer için domatesin ve sayacın ekrandaki ortası izlenir
    var heroCenter by remember { mutableStateOf<Offset?>(null) }
    var timeCenter by remember { mutableStateOf<Offset?>(null) }
    val capTarget: () -> Offset? = { heroCenter?.let { h -> timeCenter?.let { it - h } } }
    val trackHero = Modifier.onGloballyPositioned { heroCenter = it.boundsInRoot().center }
    val timeBlock: @Composable () -> Unit = {
        Box(Modifier.onGloballyPositioned { timeCenter = it.boundsInRoot().center }) {
            TimeText(state = state, color = phaseColor, big = bigTimer)
        }
    }
    val dock: @Composable () -> Unit = {
        ControlDock(
            state = state,
            starting = starting,
            armed = armed,
            color = phaseColor,
            onPhaseClick = onPhaseClick,
            onReset = onResetClick,
            onStartPause = onStartPause,
            onSkip = onSkipClick,
            soundOn = soundOn,
            onToggleSound = onToggleSound,
            onOpenDurations = onOpenDurations,
            onOpenFocus = onOpenFocus,
        )
    }
    val taskCard: @Composable () -> Unit = {
        ActiveTaskCard(task = activeTask, state = state, color = phaseColor, onClick = onOpenTasks)
    }

    // Ekran yatay ise domates solda kontroller sağda dizilir
    CompositionLocalProvider(LocalCapTarget provides capTarget) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    hero(Modifier.weight(1f, fill = false).aspectRatio(1f).then(trackHero))
                    timeBlock()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    dock()
                    taskCard()
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Domates kalan bütün yeri kaplar, alttaki kontroller başparmağa yakındır
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    hero(Modifier.sizeIn(maxWidth = 340.dp, maxHeight = 340.dp).aspectRatio(1f).then(trackHero))
                }
                timeBlock()
                Spacer(Modifier.height(10.dp))
                dock()
                Spacer(Modifier.height(10.dp))
                taskCard()
            }
        }
    }
    }

    pendingPhase?.let { phase ->
        ConfirmDialog(
            title = stringResource(R.string.switch_phase_title),
            message = stringResource(R.string.switch_phase_message),
            confirm = stringResource(R.string.switch_phase_confirm),
            onConfirm = { onSelectPhase(phase) },
            onDismiss = { pendingPhase = null },
        )
    }
    when (pendingAction) {
        PendingAction.RESET -> ConfirmDialog(
            title = stringResource(R.string.reset_title),
            message = stringResource(R.string.reset_message),
            confirm = stringResource(R.string.timer_reset),
            onConfirm = onReset,
            onDismiss = { pendingAction = null },
        )
        PendingAction.SKIP -> ConfirmDialog(
            title = stringResource(if (state.phase == Phase.FOCUS) R.string.skip_focus_title else R.string.skip_break_title),
            message = stringResource(if (state.phase == Phase.FOCUS) R.string.skip_focus_message else R.string.skip_break_message),
            confirm = stringResource(R.string.timer_skip),
            onConfirm = onSkip,
            onDismiss = { pendingAction = null },
        )
        null -> Unit
    }
}

// Onaylanınca işlemi yapıp kapanan küçük pencere
@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = {
                onConfirm()
                onDismiss()
            }) { Text(confirm) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// Kalın süre yazısı ve altında faz renginde faz adı
@Composable
private fun TimeText(state: TimerState, color: Color, big: Boolean) {
    val text = formatTime(state.remainingMillis)
    val size = when {
        big && text.length > 5 -> 76.sp
        big -> 96.sp
        text.length > 5 -> 52.sp
        else -> 64.sp
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            fontSize = size,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-1).sp,
            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = stringResource(state.phase.labelRes()),
            color = color,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier
                .clip(CircleShape)
                .background(color.copy(alpha = 0.16f))
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

// Faz seçimi ve başlat satırını tek panelde toplar
@Composable
private fun ControlDock(
    state: TimerState,
    starting: Boolean,
    armed: Boolean,
    color: Color,
    onPhaseClick: (Phase) -> Unit,
    onReset: () -> Unit,
    onStartPause: () -> Unit,
    onSkip: () -> Unit,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onOpenDurations: () -> Unit,
    onOpenFocus: () -> Unit,
) {
    Surface(
        modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PhaseSelector(selected = state.phase, onSelect = onPhaseClick)
            TimerControls(
                isRunning = state.status == TimerStatus.RUNNING || starting,
                canReset = state.inSession || armed,
                color = color,
                onReset = onReset,
                onStartPause = onStartPause,
                onSkip = onSkip,
            )
            // Ne yaptıkları yazılı seçenek düğmeleri, telefonda üstüne gelme olmadığı için
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OptionButton(
                    text = stringResource(if (soundOn) R.string.sound_on else R.string.sound_off),
                    selected = !soundOn,
                    onClick = onToggleSound,
                    modifier = Modifier.weight(1f),
                )
                OptionButton(
                    text = stringResource(R.string.focus_mode),
                    selected = false,
                    onClick = onOpenFocus,
                    modifier = Modifier.weight(1f),
                )
                OptionButton(
                    text = stringResource(R.string.durations),
                    selected = false,
                    onClick = onOpenDurations,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// Paneldeki eşit genişlikte yazılı düğme
@Composable
private fun OptionButton(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
    )
}

// Odak kısa mola ve uzun mola eşit genişlikte üç seçenek
@Composable
private fun PhaseSelector(selected: Phase, onSelect: (Phase) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .padding(4.dp),
    ) {
        Phase.entries.forEach { phase ->
            val isSelected = phase == selected
            val background by animateColorAsState(
                if (isSelected) colors.surfaceContainerLowest else Color.Transparent,
                label = "phaseBackground",
            )
            Text(
                text = stringResource(phase.labelRes()),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(background)
                    .clickable { onSelect(phase) }
                    .padding(vertical = 10.dp),
                textAlign = TextAlign.Center,
            )
        }
    }
}

// Sıfırla başlat-duraklat ve atla butonları
@Composable
private fun TimerControls(
    isRunning: Boolean,
    canReset: Boolean,
    color: Color,
    onReset: () -> Unit,
    onStartPause: () -> Unit,
    onSkip: () -> Unit,
) {
    val resetAlpha by animateFloatAsState(if (canReset) 1f else 0.35f, label = "resetAlpha")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        FilledTonalIconButton(
            onClick = onReset,
            enabled = canReset,
            modifier = Modifier.size(52.dp).alpha(resetAlpha),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_counter_clockwise),
                contentDescription = stringResource(R.string.timer_reset),
            )
        }
        FilledIconButton(
            onClick = onStartPause,
            modifier = Modifier.size(76.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = color, contentColor = Color.White),
        ) {
            Icon(
                painter = painterResource(if (isRunning) R.drawable.ic_pause_fill else R.drawable.ic_play_fill),
                contentDescription = stringResource(if (isRunning) R.string.timer_pause else R.string.timer_start),
                modifier = Modifier.size(34.dp),
            )
        }
        FilledTonalIconButton(onClick = onSkip, modifier = Modifier.size(52.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_skip_forward),
                contentDescription = stringResource(R.string.timer_skip),
            )
        }
    }
}

// Seçili görevi ya da görev seçme çağrısını ve tur noktalarını gösterir
@Composable
private fun ActiveTaskCard(task: Task?, state: TimerState, color: Color, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val base = Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(shape)
    val styled = if (task == null) {
        base.drawBehind {
            drawRoundRect(
                color = color,
                style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                cornerRadius = CornerRadius(20.dp.toPx()),
            )
        }
    } else {
        base.background(colors.primaryContainer).border(2.dp, color.copy(alpha = 0.5f), shape)
    }
    Row(
        modifier = styled.clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(color),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (task == null) "+" else "🍅", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f)) {
            if (task == null) {
                Text(stringResource(R.string.task_pick), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.task_pick_hint), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            } else {
                Text(stringResource(R.string.task_now), color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                Text(
                    task.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (task != null) {
            Text("${task.pomodoros}/${task.estimate}", fontWeight = FontWeight.Bold, color = color)
        }
        Column(horizontalAlignment = Alignment.End) {
            CycleDots(state.completedFocusCount, state.longBreakInterval, color)
            Text(
                stringResource(R.string.round_of, (state.completedFocusCount % state.longBreakInterval) + 1, state.longBreakInterval),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

// Uzun molaya kadar tamamlanan odak sayısını noktalarla gösterir
@Composable
private fun CycleDots(completed: Int, total: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (index < completed) color else color.copy(alpha = 0.22f)),
            )
        }
    }
}

// Bir saatin altında dakika:saniye, üstünde saat:dakika:saniye yazar
fun formatTime(millis: Long): String {
    val totalSeconds = (millis + 999) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    val mm = minutes.toString().padStart(2, '0')
    val ss = seconds.toString().padStart(2, '0')
    return if (hours > 0) "$hours:$mm:$ss" else "$mm:$ss"
}

// Fazın ekranda görünen adı
@StringRes
fun Phase.labelRes(): Int = when (this) {
    Phase.FOCUS -> R.string.phase_focus
    Phase.SHORT_BREAK -> R.string.phase_short_break
    Phase.LONG_BREAK -> R.string.phase_long_break
}

// Fazın domates ve butonlarda kullanılan rengi
fun Phase.color(): Color = when (this) {
    Phase.FOCUS -> FocusColor
    Phase.SHORT_BREAK -> ShortBreakColor
    Phase.LONG_BREAK -> LongBreakColor
}

// Android Studio önizlemesi için örnek bir çalışan odak state'i
@Preview(showBackground = true, heightDp = 760)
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
            activeTask = Task(id = 1, title = "Rapor yaz", estimate = 3, pomodoros = 1),
            bigTimer = false,
            onStartPause = {},
            onReset = {},
            onSkip = {},
            onSelectPhase = {},
            onOpenTasks = {},
        )
    }
}
