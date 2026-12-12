package com.example.pomodoro.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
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
