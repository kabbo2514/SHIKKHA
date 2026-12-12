package com.nctb.learn.feature.battle

import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nctb.learn.R
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkEyebrow
import com.nctb.learn.ui.components.SkHero
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkStat
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.tones

/**
 * Battle tab shell.
 *
 * There is no matches table yet, so the screen shows no invented wins, rating
 * or history — just the hero and an honest empty state. The pulse is skipped
 * when the user has turned animations off.
 */
@Composable
fun BattleScreen() {
    val context = LocalContext.current
    val animationsOn = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) > 0f

    val transition = rememberInfiniteTransition(label = "battle-pulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (animationsOn) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "pulse"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SkEyebrow(stringResource(R.string.battle_eyebrow))
            Text(
                stringResource(R.string.tab_battle),
                style = MaterialTheme.typography.headlineLarge,
                color = tones.ink,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            SkHero {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .background(Lime.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.SportsKabaddi,
                            null,
                            Modifier.size(22.dp),
                            tint = Lime
                        )
                    }
                    Text(
                        stringResource(R.string.battle_soon),
                        style = MaterialTheme.typography.titleMedium,
                        color = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                Text(
                    stringResource(R.string.battle_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkStat(stringResource(R.string.battle_won), "\u2014", Modifier.weight(1f))
                SkStat(stringResource(R.string.battle_rating), "\u2014", Modifier.weight(1f))
            }
        }

        item {
            SkCard {
                Text(
                    stringResource(R.string.battle_recent),
                    style = MaterialTheme.typography.titleMedium,
                    color = tones.ink
                )
                Text(
                    stringResource(R.string.battle_empty_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = tones.ink,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Text(
                    stringResource(R.string.battle_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                SkPill(
                    stringResource(R.string.common_soon),
                    PillTone.Orange,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    }
}
