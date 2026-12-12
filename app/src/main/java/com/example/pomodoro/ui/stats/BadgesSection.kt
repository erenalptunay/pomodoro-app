package com.example.pomodoro.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pomodoro.R
import com.example.pomodoro.data.AppData
import com.example.pomodoro.data.stats.Badges
import com.example.pomodoro.data.stats.Stats

// Rozet ızgarası, dokunulan rozetin açıklaması altta yazar
@Composable
fun BadgesSection(data: AppData, stats: Stats, onTap: () -> Unit) {
    val badges = remember(data, stats) { Badges.all(data, stats) }
    var picked by rememberSaveable { mutableStateOf(-1) }
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.badges), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("${badges.count { it.earned }} / ${badges.size}", fontWeight = FontWeight.Bold, color = colors.primary)
        }
        badges.chunked(3).forEachIndexed { row, chunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chunk.forEachIndexed { col, b ->
                    val index = row * 3 + col
                    val selected = index == picked
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (b.earned) colors.primaryContainer else colors.surfaceContainerLow)
                            .border(
                                if (selected) 2.5.dp else 1.dp,
                                when {
                                    selected -> colors.onSurface
                                    b.earned -> colors.primary
                                    else -> colors.outlineVariant
                                },
                                RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                onTap()
                                picked = if (selected) -1 else index
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp),
                    ) {
                        Text(b.icon, fontSize = 26.sp, modifier = Modifier.alpha(if (b.earned) 1f else .3f))
                        Text(
                            stringResource(b.name),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            color = if (b.earned) colors.onPrimaryContainer else colors.onSurfaceVariant,
                        )
                        if (!b.earned) {
                            Text(
                                "${b.progress.coerceAtMost(b.goal)} / ${b.goal}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
                repeat(3 - chunk.size) { Column(Modifier.weight(1f)) {} }
            }
        }
        val b = badges.getOrNull(picked)
        Text(
            if (b == null) stringResource(R.string.badge_hint)
            else "${b.icon} ${stringResource(b.name)}: ${stringResource(b.description)} " +
                if (b.earned) stringResource(R.string.badge_earned) else stringResource(R.string.badge_progress, b.progress.coerceAtMost(b.goal), b.goal),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.primaryContainer.copy(alpha = .5f))
                .padding(10.dp),
        )
    }
}
