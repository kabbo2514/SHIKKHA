package com.nctb.learn.feature.settings

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nctb.learn.R
import com.nctb.learn.core.permissions.AppPermissions
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkPermissionDialog
import com.nctb.learn.ui.theme.tones

/**
 * Profile → Settings → Privacy & permissions.
 *
 * It shows what Android allows right now and sends the student to Android
 * settings. Shikkha cannot flip these switches itself, and the text says so.
 */
@Composable
fun PermissionsCard() {
    val context = LocalContext.current
    var mic by remember { mutableStateOf(AppPermissions.micGranted(context)) }
    var notifications by remember { mutableStateOf(AppPermissions.notificationsEnabled(context)) }
    var showNotifAsk by remember { mutableStateOf(false) }
    var showNotifDenied by remember { mutableStateOf(false) }

    fun refresh() {
        mic = AppPermissions.micGranted(context)
        notifications = AppPermissions.notificationsEnabled(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refresh()
        if (!granted) {
            val activity = context as? Activity
            val permanent = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (permanent) showNotifDenied = true
        }
    }

    SkCard(padding = 0.dp) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            Column(Modifier.padding(top = 16.dp, bottom = 6.dp)) {
                Text(
                    stringResource(R.string.settings_perm_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = tones.ink
                )
                Text(
                    stringResource(R.string.settings_perm_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            PermissionRow(
                icon = Icons.Filled.Mic,
                title = stringResource(R.string.settings_perm_mic),
                note = stringResource(R.string.settings_perm_mic_note),
                status = stringResource(
                    if (mic) R.string.settings_perm_granted else R.string.settings_perm_not_granted
                ),
                granted = mic,
                action = stringResource(R.string.settings_perm_open),
                onAction = { AppPermissions.openAppSettings(context) }
            )
            PermissionRow(
                icon = Icons.Filled.Notifications,
                title = stringResource(R.string.settings_perm_notif),
                note = stringResource(R.string.settings_perm_notif_note),
                status = stringResource(
                    if (notifications) R.string.settings_perm_enabled else R.string.settings_perm_disabled
                ),
                granted = notifications,
                action = stringResource(
                    if (AppPermissions.needsNotificationRequest() && !notifications) {
                        R.string.settings_perm_turn_on
                    } else {
                        R.string.settings_perm_open
                    }
                ),
                onAction = {
                    if (AppPermissions.needsNotificationRequest() && !notifications) {
                        showNotifAsk = true
                    } else {
                        AppPermissions.openAppSettings(context)
                    }
                }
            )
            PermissionRow(
                icon = Icons.Filled.Image,
                title = stringResource(R.string.settings_perm_photo),
                note = stringResource(R.string.settings_perm_photo_note),
                status = stringResource(R.string.settings_perm_when_needed),
                granted = null,
                action = null,
                onAction = null
            )
            PermissionRow(
                icon = Icons.Filled.AttachFile,
                title = stringResource(R.string.settings_perm_docs),
                note = stringResource(R.string.settings_perm_docs_note),
                status = stringResource(R.string.settings_perm_when_needed),
                granted = null,
                action = null,
                onAction = null,
                last = true
            )
        }
    }

    if (showNotifAsk) {
        SkPermissionDialog(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.notif_explain_title),
            body = stringResource(R.string.notif_explain_body),
            allowLabel = stringResource(R.string.perm_allow),
            notNowLabel = stringResource(R.string.perm_not_now),
            onAllow = {
                showNotifAsk = false
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            },
            onDismiss = { showNotifAsk = false }
        )
    }

    if (showNotifDenied) {
        SkPermissionDialog(
            icon = Icons.Filled.Notifications,
            title = stringResource(R.string.notif_denied_title),
            body = stringResource(R.string.notif_denied_body),
            allowLabel = stringResource(R.string.perm_open_settings),
            notNowLabel = stringResource(R.string.perm_not_now),
            onAllow = {
                showNotifDenied = false
                AppPermissions.openAppSettings(context)
            },
            onDismiss = { showNotifDenied = false }
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    note: String,
    status: String,
    granted: Boolean?,
    action: String?,
    onAction: (() -> Unit)?,
    last: Boolean = false
) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(tones.soft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, Modifier.size(17.dp), tint = tones.ink)
            }
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        color = tones.ink
                    )
                    Text(
                        "  ·  $status",
                        style = MaterialTheme.typography.bodySmall,
                        color = when (granted) {
                            true -> tones.ink
                            false -> tones.muted
                            null -> tones.muted
                        }
                    )
                }
                Text(
                    note,
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
            }
            if (action != null && onAction != null) {
                Text(
                    action,
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.ink,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onAction() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
        if (!last) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(tones.line))
        }
    }
}
