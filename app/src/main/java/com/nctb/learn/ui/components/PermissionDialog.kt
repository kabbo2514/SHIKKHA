package com.nctb.learn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nctb.learn.ui.theme.tones

/**
 * Small in-app explanation shown before Android's own permission dialog.
 * It uses the Shikkha theme and plain words, and always offers "Not now".
 */
@Composable
fun SkPermissionDialog(
    icon: ImageVector,
    title: String,
    body: String,
    allowLabel: String,
    notNowLabel: String,
    onAllow: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = true)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(tones.card)
                .padding(22.dp)
        ) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(tones.soft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, Modifier.size(22.dp), tint = tones.ink)
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                color = tones.ink,
                modifier = Modifier.padding(top = 14.dp)
            )
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = tones.muted,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    SkButton(
                        text = notNowLabel,
                        kind = SkButtonKind.Outline,
                        onClick = onDismiss
                    )
                }
                Box(Modifier.weight(1f)) {
                    SkButton(text = allowLabel, onClick = onAllow)
                }
            }
        }
    }
}
