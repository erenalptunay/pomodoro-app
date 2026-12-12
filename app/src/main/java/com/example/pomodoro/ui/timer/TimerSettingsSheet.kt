package com.example.pomodoro.ui.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pomodoro.R
import com.example.pomodoro.data.settings.AppSettings
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Sayaç ekranından açılan süre ve otomatik başlatma paneli
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerSettingsSheet(
    settings: AppSettings,
    inSession: Boolean,
    onFocus: (Int) -> Unit,
    onShort: (Int) -> Unit,
    onLong: (Int) -> Unit,
    onInterval: (Int) -> Unit,
    onAutoStart: (Boolean) -> Unit,
    onStepSounds: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.timer_settings),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.durations_in_minutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
                // Sadece bu paneldeki düğme seslerini açıp kapatır
                // Açıkken dolu renkli hap, kapalıyken çerçeveli ve soluk görünür
                val on = settings.stepSounds
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (on) colors.primary else Color.Transparent)
                        .border(1.5.dp, if (on) colors.primary else colors.outline, RoundedCornerShape(50))
                        .clickable { onStepSounds(!on) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (on) "🔊" else "🔇", fontSize = 16.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.step_sounds),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (on) null else TextDecoration.LineThrough,
                        color = if (on) colors.onPrimary else colors.onSurfaceVariant,
                    )
                }
            }

            // Her satır ince bir çizgiyle ayrılır
            val divider = @Composable { HorizontalDivider(color = colors.outlineVariant) }
            DurationRow(stringResource(R.string.phase_focus), settings.focusMinutes, AppSettings.FOCUS_RANGE, quick = true, onChange = onFocus)
            divider()
            DurationRow(stringResource(R.string.phase_short_break), settings.shortBreakMinutes, AppSettings.SHORT_RANGE, quick = true, onChange = onShort)
            divider()
            DurationRow(stringResource(R.string.phase_long_break), settings.longBreakMinutes, AppSettings.LONG_RANGE, quick = true, onChange = onLong)
            divider()
            DurationRow(stringResource(R.string.long_break_interval), settings.longBreakInterval, AppSettings.INTERVAL_RANGE, quick = false, onChange = onInterval)
            divider()

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.auto_start), style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(R.string.auto_start_hint), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Switch(checked = settings.autoStartNext, onCheckedChange = onAutoStart)
            }

            if (inSession) InfoBox(stringResource(R.string.duration_note_title), stringResource(R.string.duration_note))
            if (settings.fastMode) InfoBox(stringResource(R.string.fast_mode_on), stringResource(R.string.fast_mode_note))

            val isDefault = settings.focusMinutes == AppSettings.DEFAULT_FOCUS &&
                settings.shortBreakMinutes == AppSettings.DEFAULT_SHORT &&
                settings.longBreakMinutes == AppSettings.DEFAULT_LONG &&
                settings.longBreakInterval == AppSettings.DEFAULT_INTERVAL
            divider()
            // Varsayılana dön önce onay ister, Tamam paneli kapatır
            var confirmDefaults by remember { mutableStateOf(false) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = { confirmDefaults = true },
                    enabled = !isDefault,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.reset_defaults)) }
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.done), fontWeight = FontWeight.Bold) }
            }
            if (confirmDefaults) {
                AlertDialog(
                    onDismissRequest = { confirmDefaults = false },
                    title = { Text(stringResource(R.string.reset_defaults_title)) },
                    text = { Text(stringResource(R.string.reset_defaults_message)) },
                    confirmButton = {
                        TextButton(onClick = {
                            onResetDefaults()
                            confirmDefaults = false
                        }) { Text(stringResource(R.string.reset_defaults), fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = {
                        TextButton(onClick = { confirmDefaults = false }) { Text(stringResource(R.string.cancel)) }
                    },
                )
            }
        }
    }
}

// Etiket üstte, altında eksi sayı ve artı düğmeleri, istenirse ±5 ve ±10
@Composable
private fun DurationRow(
    label: String,
    value: Int,
    range: IntRange,
    quick: Boolean,
    onChange: (Int) -> Unit,
) {
    var draft by remember(value) { mutableStateOf(TextFieldValue(value.toString())) }
    // Yazılan ama onaylanmamış değer düğmelere basınca önce alınır
    val current = { draft.text.toIntOrNull()?.coerceIn(range) ?: value }
    val set: (Int) -> Unit = { next ->
        val clamped = next.coerceIn(range)
        draft = TextFieldValue(clamped.toString())
        if (clamped != value) onChange(clamped)
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (quick) {
                QuickButton("−10", current() > range.first) { set(current() - 10) }
                QuickButton("−5", current() > range.first) { set(current() - 5) }
            }
            StepButton("−", current() > range.first) { set(current() - 1) }
            NumberBox(
                value = draft,
                onValueChange = { if (it.text.length <= 3 && it.text.all(Char::isDigit)) draft = it },
                onCommit = { set(current()) },
                modifier = Modifier.weight(1f),
                label = label,
            )
            StepButton("+", current() < range.last) { set(current() + 1) }
            if (quick) {
                QuickButton("+5", current() < range.last) { set(current() + 5) }
                QuickButton("+10", current() < range.last) { set(current() + 10) }
            }
        }
    }
}

// Dokununca içeriği seçili gelen ve rakam klavyesi açan sayı kutusu
@Composable
private fun NumberBox(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onCommit: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = TextStyle(
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            color = colors.onSurface,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            onCommit()
            focusManager.clearFocus()
        }),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceContainerHigh)
            .border(2.dp, if (focused) colors.primary else colors.outlineVariant, RoundedCornerShape(14.dp))
            .semantics { contentDescription = label }
            .onFocusChanged { state ->
                if (state.isFocused && !focused) onValueChange(value.copy(selection = TextRange(0, value.text.length)))
                if (!state.isFocused && focused) onCommit()
                focused = state.isFocused
            },
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.Center) { inner() }
        },
    )
}

// Basılı tutunca hızlanarak tekrar eden büyük artı eksi düğmesi
@Composable
private fun StepButton(text: String, enabled: Boolean, onStep: () -> Unit) {
    val latest by rememberUpdatedState(onStep)
    val latestEnabled by rememberUpdatedState(enabled)
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else .35f)
            .clip(CircleShape)
            .background(colors.primaryContainer)
            .semantics {
                role = Role.Button
                onClick { if (latestEnabled) latest(); true }
            }
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        awaitFirstDown()
                        if (!latestEnabled) return@awaitEachGesture
                        latest()
                        val repeat = launch {
                            var wait = 420L
                            delay(wait)
                            while (latestEnabled) {
                                latest()
                                wait = (wait * 0.8).toLong().coerceAtLeast(60L)
                                delay(wait)
                            }
                        }
                        waitForUpOrCancellation()
                        repeat.cancel()
                    }
                }
            },
    ) {
        Text(text, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
    }
}

// Beşer onar değiştiren küçük düğme
@Composable
private fun QuickButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    val latest by rememberUpdatedState(onClick)
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .width(44.dp)
            .height(36.dp)
            .alpha(if (enabled) 1f else .35f)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceContainerHigh)
            .semantics {
                role = Role.Button
                onClick { if (enabled) latest(); true }
            }
            .pointerInput(enabled) {
                awaitEachGesture {
                    awaitFirstDown()
                    if (enabled && waitForUpOrCancellation() != null) latest()
                }
            },
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
    }
}

// Vurgu renginde çerçeveli bilgi kutusu
@Composable
private fun InfoBox(title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.primaryContainer)
            .border(1.5.dp, colors.primary.copy(alpha = .5f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(22.dp).clip(CircleShape).background(colors.primary),
        ) { Text("i", color = colors.onPrimary, fontWeight = FontWeight.Bold) }
        Column {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(2.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
        }
    }
}
