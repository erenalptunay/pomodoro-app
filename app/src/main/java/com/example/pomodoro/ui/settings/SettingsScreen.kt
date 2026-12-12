package com.example.pomodoro.ui.settings

import com.example.pomodoro.data.settings.AppLanguage
import androidx.compose.ui.platform.LocalContext
import android.app.Activity
import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pomodoro.PomodoroApplication
import com.example.pomodoro.R
import com.example.pomodoro.data.settings.AppSettings
import com.example.pomodoro.data.settings.ThemeMode
import com.example.pomodoro.sound.Sfx
import com.example.pomodoro.ui.components.DangerConfirmDialog
import com.example.pomodoro.ui.theme.PaletteColor
import kotlinx.coroutines.launch

// Ayarları kaydeder, her değişiklikte uygun sesi çalar
class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PomodoroApplication
    private val repo = app.settingsRepository
    val settings = app.settings

    private fun edit(sfx: Sfx = Sfx.SELECT, block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
            app.sounds.play(sfx)
        }
    }

    fun setThemeMode(v: ThemeMode) = edit { repo.setThemeMode(v) }
    fun setLanguage(activity: Activity, code: String) {
        app.sounds.play(Sfx.SELECT)
        AppLanguage.set(activity, code)
    }
    fun setThemeColor(v: Int) = edit { repo.setThemeColor(v) }
    fun setAccentColor(v: Int) = edit { repo.setAccentColor(v) }
    fun setFontScale(v: Int) = edit { repo.setFontScale(v) }
    fun setBigTimer(v: Boolean) = edit(Sfx.SWITCH) { repo.setBigTimer(v) }
    fun setKnife(v: Boolean) = edit(Sfx.SWITCH) { repo.setKnifeAnimation(v) }
    fun setFastMode(v: Boolean) = edit(Sfx.SWITCH) { repo.setFastMode(v) }
    fun setNotifications(v: Boolean) = edit(Sfx.SWITCH) { repo.setNotifications(v) }
    fun setButtonSounds(v: Boolean) = edit(Sfx.SWITCH) { repo.setButtonSounds(v) }
    fun setSoundOn(v: Boolean) = edit(Sfx.SWITCH) { repo.setSoundOn(v) }

    // Kaydırıcı bırakılınca düzeyi kaydeder ve o düzeyde örnek çalar
    fun setVolume(v: Int) {
        viewModelScope.launch { repo.setVolume(v) }
        app.sounds.preview(v)
    }

    // Görevleri istatistikleri ve bütün ayarları siler
    fun resetApp() {
        app.sounds.play(Sfx.DELETE)
        app.timer.reset()
        app.repository.clearAll()
        viewModelScope.launch { repo.clearAll() }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(modifier: Modifier = Modifier, viewModel: SettingsViewModel = viewModel()) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    var confirmReset by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }

        item {
            Card(stringResource(R.string.appearance)) {
                // Dil adları her dilde kendi yazılışıyla görünür
                val activity = LocalContext.current as Activity
                val language = remember { AppLanguage.get(activity) }
                Label(stringResource(R.string.language))
                Segmented(
                    options = listOf(AppLanguage.TURKISH to "Türkçe", AppLanguage.ENGLISH to "English"),
                    selected = language,
                    onPick = { if (it != language) viewModel.setLanguage(activity, it) },
                )
                Label(stringResource(R.string.theme))
                Segmented(
                    options = listOf(
                        ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                        ThemeMode.LIGHT to stringResource(R.string.theme_light),
                        ThemeMode.DARK to stringResource(R.string.theme_dark),
                    ),
                    selected = s.themeMode,
                    onPick = { if (it != s.themeMode) viewModel.setThemeMode(it) },
                )
                Label(stringResource(R.string.theme_color))
                Swatches(s.themeColor) { if (it != s.themeColor) viewModel.setThemeColor(it) }
                Label(stringResource(R.string.accent_color))
                Swatches(s.accentColor) { if (it != s.accentColor) viewModel.setAccentColor(it) }
                Label(stringResource(R.string.text_size))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(14, 17, 20, 23).forEachIndexed { i, size ->
                        val on = i == s.fontScale
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { if (!on) viewModel.setFontScale(i) }
                                .padding(vertical = 10.dp),
                        ) {
                            Text(
                                "A",
                                fontSize = size.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
                Toggle(stringResource(R.string.big_timer), stringResource(R.string.big_timer_hint), s.bigTimer, viewModel::setBigTimer)
                Toggle(stringResource(R.string.knife_animation), stringResource(R.string.knife_animation_hint), s.knifeAnimation, viewModel::setKnife)
            }
        }

        item {
            Card(stringResource(R.string.sounds)) {
                Toggle(stringResource(R.string.all_sounds), stringResource(R.string.all_sounds_hint), s.soundOn, viewModel::setSoundOn)
                VolumeRow(s, viewModel::setVolume)
                Toggle(stringResource(R.string.button_sounds), stringResource(R.string.button_sounds_hint), s.buttonSounds, viewModel::setButtonSounds)
            }
        }

        item {
            Card(stringResource(R.string.behaviour)) {
                Toggle(stringResource(R.string.notifications), stringResource(R.string.notifications_hint), s.notifications, viewModel::setNotifications)
                Toggle(stringResource(R.string.fast_mode), stringResource(R.string.fast_mode_hint), s.fastMode, viewModel::setFastMode)
            }
        }

        item {
            Card(stringResource(R.string.reset_section)) {
                Text(
                    stringResource(R.string.reset_app_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.reset_app), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (confirmReset) {
        DangerConfirmDialog(
            title = stringResource(R.string.reset_app_title),
            message = stringResource(R.string.reset_app_message),
            confirm = stringResource(R.string.reset_app_confirm),
            onConfirm = viewModel::resetApp,
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun Card(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        content()
    }
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .padding(4.dp),
    ) {
        options.forEach { (value, label) ->
            val on = value == selected
            Text(
                label,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                color = if (on) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (on) colors.primary else Color.Transparent)
                    .clickable { onPick(value) }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

// Sekiz renklik palet, seçili rengin adı altta yazar
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(selected: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaletteColor.entries.forEachIndexed { i, p ->
                val on = i == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(p.color)
                        .border(if (on) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        .clickable { onPick(i) },
                ) { if (on) Text("✓", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
        Text(stringResource(PaletteColor.at(selected).label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Toggle(title: String, hint: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!value) }
            .padding(vertical = 4.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = value, onCheckedChange = onChange)
    }
}

// Kaydırırken yüzde yazar, bırakınca kaydeder ve örnek çalar
@Composable
private fun VolumeRow(s: AppSettings, onSet: (Int) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var value by remember { mutableFloatStateOf(s.volume.toFloat()) }
    if (!dragging) value = s.volume.toFloat()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.volume), fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.percent_format, value.toInt()), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔈", modifier = Modifier.width(28.dp))
            Slider(
                value = value,
                onValueChange = {
                    dragging = true
                    value = it
                },
                onValueChangeFinished = {
                    dragging = false
                    onSet(value.toInt())
                },
                valueRange = 0f..100f,
                enabled = s.soundOn,
                modifier = Modifier.weight(1f),
            )
            Text("🔊", modifier = Modifier.width(28.dp), textAlign = TextAlign.End)
        }
    }
}
