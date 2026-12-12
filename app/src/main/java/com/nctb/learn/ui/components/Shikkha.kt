package com.nctb.learn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.ui.theme.Green
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.Orange
import com.nctb.learn.ui.theme.tones

/*
 * Component kit transcribed from Shikkha's CSS classes:
 * .card / .hero / .tile / .pill / .btn / .stat / .seg / .bar / .glyph
 * .avatar / .icon-btn / .week / .lb / .nav
 */

@Composable
fun SkCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    radius: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(tones.card)
            .border(1.dp, tones.line, RoundedCornerShape(radius))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(padding),
        content = content
    )
}

enum class PillTone { Lime, Ghost, Soft, Orange, GreenSoft }

@Composable
fun SkPill(
    text: String,
    tone: PillTone = PillTone.Soft,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    val bg = when (tone) {
        PillTone.Lime -> Lime
        PillTone.Ghost -> Color.White.copy(alpha = 0.10f)
        PillTone.Soft -> tones.soft
        PillTone.Orange -> Color(0xFF3A2418)
        PillTone.GreenSoft -> tones.green2
    }
    val fg = when (tone) {
        PillTone.Lime -> Green
        PillTone.Ghost -> Color.White
        PillTone.Soft -> tones.ink
        PillTone.Orange -> Color(0xFFFFA070)
        PillTone.GreenSoft -> Lime
    }
    Row(
        modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(13.dp), tint = fg)
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
            color = fg
        )
    }
}

/** .hero — deep green panel with the lime ring decoration. */
@Composable
fun SkHero(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(tones.green)
    ) {
        Box(
            Modifier
                .offset(x = 250.dp, y = (-60).dp)
                .size(190.dp)
                .border(34.dp, Lime.copy(alpha = 0.12f), CircleShape)
        )
        Column(Modifier.padding(20.dp), content = content)
    }
}

/** .tile — the 2-up quick action button. */
@Composable
fun SkTile(
    icon: ImageVector,
    title: String,
    sub: String,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (dark) tones.nav else tones.card)
            .border(1.dp, if (dark) tones.nav else tones.line, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (dark) Lime else tones.soft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(19.dp), tint = if (dark) Green else tones.ink)
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (dark) Color.White else tones.ink)
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall,
                color = if (dark) Color.White.copy(alpha = 0.6f) else tones.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** .stat — label above a big number. */
@Composable
fun SkStat(label: String, value: String, modifier: Modifier = Modifier) {
    SkCard(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tones.muted)
        Spacer(Modifier.height(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp, letterSpacing = (-0.7).sp),
            color = tones.ink
        )
    }
}

/** .seg — segmented control. */
@Composable
fun SkSeg(
    options: List<String>,
    selected: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(tones.soft)
            .padding(4.dp)
    ) {
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (on) tones.card else Color.Transparent)
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    option,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (on) tones.ink else tones.muted
                )
            }
        }
    }
}

/** .bar — 6dp progress track. */
@Composable
fun SkBar(pct: Float, modifier: Modifier = Modifier, color: Color = tones.lime) {
    Box(
        modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(99.dp))
            .background(tones.soft)
    ) {
        Box(
            Modifier
                .fillMaxWidth(pct.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(99.dp))
                .background(color)
        )
    }
}

/** .glyph — 42dp rounded subject badge. */
@Composable
fun SkGlyph(text: String, modifier: Modifier = Modifier, size: Dp = 42.dp, lime: Boolean = false) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size / 3))
            .background(if (lime) Lime else Color(0xFF1F3A2E)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
            color = if (lime) Green else Lime
        )
    }
}

/** .avatar */
@Composable
fun SkAvatar(text: String, modifier: Modifier = Modifier, size: Dp = 40.dp, lime: Boolean = false) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (lime) Lime else tones.green),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = (size.value * 0.35f).sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = if (lime) Green else Lime
        )
    }
}

enum class SkButtonKind { Primary, Lime, Outline }

@Composable
fun SkButton(
    text: String,
    modifier: Modifier = Modifier,
    kind: SkButtonKind = SkButtonKind.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    val bg = when (kind) {
        SkButtonKind.Primary -> tones.primaryBtn
        SkButtonKind.Lime -> Lime
        SkButtonKind.Outline -> tones.card
    }
    val fg = when (kind) {
        SkButtonKind.Primary -> tones.onPrimaryBtn
        SkButtonKind.Lime -> Green
        SkButtonKind.Outline -> tones.ink
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.4f))
            .then(
                if (kind == SkButtonKind.Outline)
                    Modifier.border(1.dp, tones.line, RoundedCornerShape(16.dp)) else Modifier
            )
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) fg else fg.copy(alpha = 0.6f)
        )
        if (icon != null) {
            Spacer(Modifier.width(8.dp))
            Icon(icon, null, Modifier.size(18.dp), tint = fg)
        }
    }
}

/** .in — 48dp rounded input. */
@Composable
fun SkField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tones.card)
            .border(1.dp, tones.line, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = tones.muted, maxLines = 1)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = tones.ink),
            singleLine = true,
            cursorBrush = SolidColor(Lime),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** .icon-btn — 40dp round button, optional notification dot. */
@Composable
fun SkIconBtn(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    dot: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(tones.card)
            .border(1.dp, tones.line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, Modifier.size(19.dp), tint = tint ?: tones.ink)
        if (dot) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 10.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Orange)
                    .border(2.dp, tones.card, CircleShape)
            )
        }
    }
}

/** .week — seven streak cells inside the hero. */
@Composable
fun SkWeekStrip(done: Int, today: Int, modifier: Modifier = Modifier) {
    val days = listOf("S", "M", "T", "W", "T", "F", "S")
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEachIndexed { index, label ->
            val isDone = index < done
            val isToday = index == today
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isDone) Lime else Color.White.copy(alpha = 0.08f))
                        .then(
                            if (isToday) Modifier.drawBehind {
                                drawRoundRect(
                                    color = Lime.copy(alpha = 0.7f),
                                    cornerRadius = CornerRadius(12.dp.toPx()),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
                                    )
                                )
                            } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isDone) Icon(Icons.Filled.Check, null, Modifier.size(15.dp), tint = Green)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.6f)
                )
            }
        }
    }
}

/** .nav — the floating 5-slot bottom bar. */
data class SkNavTab(val key: String, val label: String, val icon: ImageVector)

@Composable
fun SkNav(tabs: List<SkNavTab>, current: String, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(66.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(tones.nav)
            .padding(7.dp)
    ) {
        tabs.forEach { tab ->
            val on = tab.key == current
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (on) Lime else Color.Transparent)
                    .clickable { onSelect(tab.key) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    tab.icon,
                    null,
                    Modifier.size(20.dp),
                    tint = if (on) Green else Color.White.copy(alpha = 0.55f)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    tab.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        letterSpacing = 0.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (on) Green else Color.White.copy(alpha = 0.55f)
                )
            }
        }
    }
}

/** .eyebrow */
@Composable
fun SkEyebrow(text: String, color: Color = tones.muted) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = color
    )
}

/** Back header used by overlays: round back button, centred title. */
@Composable
fun SkBackHeader(title: String, onBack: () -> Unit, subtitle: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SkIconBtn(Icons.Filled.ArrowBack, onClick = onBack)
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = tones.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tones.muted)
            }
        }
        Spacer(Modifier.width(40.dp))
    }
}

/** .lb — one leaderboard row. */
@Composable
fun SkRankRow(
    rank: String,
    initials: String,
    name: String,
    xp: String,
    modifier: Modifier = Modifier,
    me: Boolean = false
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (me) Color(0xFF1D3A25) else Color.Transparent)
            .padding(horizontal = if (me) 10.dp else 0.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            rank,
            style = MaterialTheme.typography.titleSmall,
            color = tones.muted,
            modifier = Modifier.width(22.dp),
            textAlign = TextAlign.Center
        )
        SkAvatar(initials, size = 36.dp)
        Text(
            name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = tones.ink,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(xp, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = tones.ink)
    }
}

/** On-palette switch for settings rows. */
@Composable
fun SkToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = Green,
            checkedTrackColor = tones.lime,
            checkedBorderColor = tones.lime,
            uncheckedThumbColor = tones.muted,
            uncheckedTrackColor = tones.soft,
            uncheckedBorderColor = tones.line
        )
    )
}

/** One settings / menu row: glyph, title, subtitle, trailing slot. */
@Composable
fun SkMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(if (dark) Lime else tones.soft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                null,
                Modifier.size(18.dp),
                tint = if (dark) Green else tones.ink
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tones.ink)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) trailing() else if (onClick != null) SkChevron()
    }
}

@Composable
fun SkChevron(tint: Color = tones.muted) {
    Icon(Icons.Filled.ArrowForward, null, Modifier.size(16.dp), tint = tint)
}

@Composable
fun SkBellDot(onClick: () -> Unit) {
    SkIconBtn(Icons.Filled.Notifications, dot = true, onClick = onClick)
}

@Composable
fun SkSheetGrabber() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        Box(
            Modifier
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(tones.line)
        )
    }
}
