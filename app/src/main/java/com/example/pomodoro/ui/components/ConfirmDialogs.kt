package com.example.pomodoro.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import com.example.pomodoro.R
import kotlinx.coroutines.delay

// Silme gibi geri alınamayan işler için onay penceresi
// Kırmızı onay düğmesi yanlışlıkla basılmasın diye iki saniye kilitli kalır
@Composable
fun DangerConfirmDialog(
    title: String,
    message: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    lockSeconds: Int = 2,
) {
    var left by remember { mutableIntStateOf(lockSeconds) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1_000)
            left--
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                enabled = left == 0,
                onClick = {
                    onConfirm()
                    onDismiss()
                },
            ) {
                Text(
                    if (left > 0) "$confirm ($left)" else confirm,
                    color = if (left > 0) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// Sayfanın en altındaki silme bölümü: kesik çizgiyle ayrılır, ortada kırmızı çerçeveli hap düğme durur
@Composable
fun DangerResetSection(text: String, enabled: Boolean, onClick: () -> Unit) {
    val red = MaterialTheme.colorScheme.error
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().height(1.dp)) {
            drawLine(
                line, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = size.height,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
            )
        }
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.5.dp, if (enabled) red.copy(alpha = .6f) else line),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = red, containerColor = red.copy(alpha = .06f)),
            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp),
            modifier = Modifier.padding(top = 18.dp),
        ) { Text(text, fontWeight = FontWeight.SemiBold) }
    }
}
