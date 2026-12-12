package com.nctb.learn.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nctb.learn.R
import com.nctb.learn.core.data.Profile
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkBackHeader
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.SkToggle
import com.nctb.learn.ui.theme.tones

/**
 * Settings & privacy.
 *
 * Language and theme are device settings; the switches below them are stored on
 * the account (notification_prefs) so they follow the student to another phone.
 */
@Composable
fun SettingsScreen(
    profile: Profile?,
    isDark: Boolean,
    language: String,
    onBack: () -> Unit,
    onToggleDark: () -> Unit,
    onToggleLanguage: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SkBackHeader(stringResource(R.string.settings_title), onBack) }

        item {
            SkCard(padding = 0.dp) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RowIcon(Icons.Filled.Language)
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(
                                stringResource(R.string.settings_language),
                                style = MaterialTheme.typography.titleSmall,
                                color = tones.ink
                            )
                            Text(
                                stringResource(R.string.settings_language_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.muted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "EN",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (language == "en") tones.ink else tones.muted
                            )
                            SkToggle(checked = language == "bn", onCheckedChange = { onToggleLanguage() })
                            Text(
                                "বাং",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (language == "bn") tones.ink else tones.muted
                            )
                        }
                    }
                    Divider()
                    PrefSwitch(
                        icon = Icons.Filled.DarkMode,
                        title = stringResource(R.string.settings_dark),
                        subtitle = null,
                        checked = isDark,
                        onChange = { onToggleDark() }
                    )
                }
            }
        }

        item {
            SkCard(padding = 0.dp) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    PrefSwitch(
                        icon = Icons.Filled.Public,
                        title = stringResource(R.string.settings_online),
                        subtitle = stringResource(R.string.settings_online_note),
                        checked = state.prefs.showOnline,
                        onChange = { viewModel.setPref("show_online", it) }
                    )
                    Divider()
                    PrefSwitch(
                        icon = Icons.Filled.Smartphone,
                        title = stringResource(R.string.settings_lock),
                        subtitle = stringResource(R.string.settings_lock_note),
                        checked = state.prefs.showMessageText,
                        onChange = { viewModel.setPref("show_message_text", it) }
                    )
                    Divider()
                    PrefSwitch(
                        icon = Icons.Filled.NightsStay,
                        title = stringResource(R.string.settings_quiet),
                        subtitle = stringResource(R.string.settings_quiet_note),
                        checked = state.prefs.quietHours,
                        onChange = { viewModel.setPref("quiet_hours", it) }
                    )
                }
            }
        }

        item {
            SkCard {
                Text(
                    stringResource(R.string.premium_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = tones.ink
                )
                Text(
                    if (profile?.canWatchVideos == true) stringResource(R.string.premium_on)
                    else stringResource(R.string.premium_off),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (profile?.canWatchVideos == true) tones.ink else tones.muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    stringResource(R.string.premium_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                SkPill(
                    if (profile?.canWatchVideos == true) stringResource(R.string.premium_on)
                    else stringResource(R.string.premium_off_note),
                    if (profile?.canWatchVideos == true) PillTone.Lime else PillTone.Soft,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        item {
            SkCard {
                Text(
                    stringResource(R.string.settings_privacy),
                    style = MaterialTheme.typography.titleMedium,
                    color = tones.ink
                )
                Text(
                    stringResource(R.string.settings_privacy_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        item { PermissionsCard() }

        item {
            SkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RowIcon(Icons.Filled.Lock)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(
                            stringResource(R.string.settings_blocked),
                            style = MaterialTheme.typography.titleSmall,
                            color = tones.ink
                        )
                        Text(
                            stringResource(R.string.settings_blocked_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = tones.muted
                        )
                    }
                }
            }
        }

        item {
            Text(
                stringResource(R.string.settings_profile_note),
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted
            )
        }
    }
}

@Composable
private fun RowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(tones.soft),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(17.dp), tint = tones.ink)
    }
}

@Composable
private fun PrefSwitch(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RowIcon(icon)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tones.ink)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
            }
        }
        SkToggle(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(tones.line))
}
