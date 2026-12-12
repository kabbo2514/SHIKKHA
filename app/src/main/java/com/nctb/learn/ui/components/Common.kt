package com.nctb.learn.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import com.nctb.learn.ui.theme.Amber
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.Muted
import com.nctb.learn.ui.theme.Rose
import com.nctb.learn.ui.theme.Violet
import com.nctb.learn.ui.theme.tones
import com.nctb.learn.ui.util.dayKey
import java.util.Calendar

/* ------------------------------------------------------------------ */
/*  Brand & hero                                                       */
/* ------------------------------------------------------------------ */

val HeroBrush = Brush.verticalGradient(
    listOf(Color(0xFF2E9BF0), Color(0xFF1360B4), Color(0xFF0B4D93))
)

@Composable
fun BrandMark(size: Dp = 38.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(HeroBrush),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

/**
 * The dashboard hero: deep navy gradient, violet/emerald glows and a dotted
 * overlay, exactly like `.hero` in the reference.
 */
@Composable
fun Hero(
    greeting: String,
    headline: String,
    accent: String,
    subtitle: String,
    streak: Int,
    streakDone: Boolean,
    stats: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val dot = 1.dp
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF12325C), Color(0xFF0B1D33), Color(0xFF0A1626)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Violet.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(size.width * 0.95f, -size.height * 0.15f),
                    radius = size.width * 0.85f
                )
            )
            drawRect(
                Brush.radialGradient(
                    colors = listOf(Emerald.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(0f, size.height * 1.1f),
                    radius = size.width * 0.7f
                )
            )
            val step = 20.dp.toPx()
            var x = 0f
            while (x < size.width) {
                val a = (1f - x / size.width).coerceIn(0f, 1f) * 0.28f * 0.55f
                if (a > 0.004f) {
                    var y = 0f
                    while (y < size.height) {
                        drawCircle(Color.White.copy(alpha = a), dot.toPx() * 0.8f, Offset(x, y))
                        y += step
                    }
                }
                x += step
            }
        }

        Column(Modifier.padding(horizontal = 22.dp, vertical = 22.dp)) {
            Text(
                greeting.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.5.sp,
                color = Color.White.copy(alpha = 0.6f)
            )
            Row(Modifier.padding(top = 6.dp)) {
                Text(
                    headline,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 25.sp),
                    color = Color.White
                )
                Text(
                    " $accent",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 25.sp),
                    color = Color(0xFF9BD5FF)
                )
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 20.sp),
                color = Color.White.copy(alpha = 0.68f),
                modifier = Modifier.padding(top = 8.dp)
            )

            Row(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                    .padding(start = 4.dp, end = 11.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFFB347), Color(0xFFF2653B)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    " $streak streak",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
                if (streakDone) {
                    Text(
                        " · done today",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            Row(
                modifier = Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                stats.forEach { (label, value) ->
                    Column {
                        Text(
                            value,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 22.sp,
                                letterSpacing = (-0.8).sp
                            ),
                            color = Color.White
                        )
                        Text(
                            label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            letterSpacing = 1.sp,
                            color = Color.White.copy(alpha = 0.52f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Cards & sections                                                   */
/* ------------------------------------------------------------------ */

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, tones.line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
fun CardHead(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
fun SectionHead(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp))
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = tones.faint,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        action?.invoke()
    }
}

@Composable
fun StatCard(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    sub: String? = null,
    tone: ComposeColor = Blue
) {
    AppCard(modifier = modifier, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tone.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(16.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = tones.mutedOrMuted(),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 25.sp),
                color = MaterialTheme.colorScheme.onSurface
            )
            unit?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = tones.faint,
                    modifier = Modifier.padding(start = 3.dp, bottom = 3.dp)
                )
            }
        }
        sub?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

private val subjectPalettes = listOf(
    listOf(Color(0xFF2E9BF0), Color(0xFF1360B4)),
    listOf(Color(0xFF10B98B), Color(0xFF0A7157)),
    listOf(Color(0xFF8B6BEA), Color(0xFF5738B5)),
    listOf(Color(0xFFEE9B1C), Color(0xFFB06A05)),
    listOf(Color(0xFFEE5C7D), Color(0xFFB22B4C))
)

fun subjectBrush(index: Int): Brush {
    val pair = subjectPalettes[((index % subjectPalettes.size) + subjectPalettes.size) % subjectPalettes.size]
    return Brush.linearGradient(pair, start = Offset.Zero, end = Offset.Infinite)
}

@Composable
fun SubjectGlyph(glyph: String, index: Int, size: Dp = 42.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(subjectBrush(index)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            glyph,
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = (size.value * 0.33f).sp),
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun SubjectRow(
    name: String,
    subtitle: String,
    glyph: String,
    gradientIndex: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SubjectGlyph(glyph, gradientIndex)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = tones.faint,
            modifier = Modifier.size(18.dp)
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Tags, chips, pills                                                 */
/* ------------------------------------------------------------------ */

enum class TagTone { Blue, Green, Amber, Rose, Violet, Grey }

fun toneColor(tone: TagTone): Color = when (tone) {
    TagTone.Blue -> Blue
    TagTone.Green -> Emerald
    TagTone.Amber -> Amber
    TagTone.Rose -> Rose
    TagTone.Violet -> Violet
    TagTone.Grey -> Muted
}

@Composable
fun Tag(
    text: String,
    tone: TagTone = TagTone.Grey,
    modifier: Modifier = Modifier
) {
    val color = toneColor(tone)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (tone == TagTone.Grey) tones.surface3 else color.copy(alpha = 0.13f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (tone == TagTone.Grey) tones.mutedOrMuted() else color,
            maxLines = 1
        )
    }
}

fun statusTone(status: String): TagTone = when (status) {
    "approved", "active", "submitted" -> TagTone.Green
    "pending", "draft", "in_progress" -> TagTone.Amber
    "admin" -> TagTone.Violet
    "rejected", "suspended", "banned", "deleted" -> TagTone.Rose
    else -> TagTone.Grey
}

@Composable
fun StatusTag(status: String, modifier: Modifier = Modifier) {
    Tag(
        status.replaceFirstChar { it.uppercase() },
        statusTone(status),
        modifier
    )
}

@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val shape = CircleShape
    Row(
        modifier = modifier
            .height(30.dp)
            .clip(shape)
            .background(if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (active) MaterialTheme.colorScheme.onSurface else tones.line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (active) MaterialTheme.colorScheme.surface else tones.mutedOrMuted(),
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) MaterialTheme.colorScheme.surface else tones.mutedOrMuted()
        )
    }
}

@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tones.surface3)
            .border(1.dp, tones.line, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.onSurface else tones.mutedOrMuted()
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Progress, ring, heatmap                                            */
/* ------------------------------------------------------------------ */

@Composable
fun ProgressBar(
    percent: Int,
    modifier: Modifier = Modifier,
    color: Color = Blue,
    height: Dp = 7.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(tones.surface3)
    ) {
        Box(
            Modifier
                .fillMaxWidth((percent.coerceIn(0, 100)) / 100f)
                .height(height)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(color.copy(alpha = 0.75f), color)
                    )
                )
        )
    }
}

@Composable
fun Ring(
    percent: Int,
    modifier: Modifier = Modifier,
    size: Dp = 78.dp,
    color: Color = Blue,
    label: String? = null
) {
    val trackColor = tones.surface3
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.toPx() * 0.11f
            val inset = stroke / 2
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * (percent.coerceIn(0, 100) / 100f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(this.size.width - stroke, this.size.height - stroke),
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            label ?: "$percent%",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp)
        )
    }
}

@Composable
fun Heatmap(
    counts: Map<String, Int>,
    modifier: Modifier = Modifier,
    weeks: Int = 16
) {
    val today = Calendar.getInstance()
    val cells = (0 until weeks * 7).map { index ->
        val back = weeks * 7 - 1 - index
        val cal = today.clone() as Calendar
        cal.add(Calendar.DAY_OF_YEAR, -back)
        cal.time
    }
    Column(modifier) {
        for (weekday in 0 until 7) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (week in 0 until weeks) {
                    val date = cells[week * 7 + weekday]
                    val n = counts[dayKey(date)] ?: 0
                    val level = when {
                        n == 0 -> 0
                        n < 2 -> 1
                        n < 4 -> 2
                        n < 7 -> 3
                        else -> 4
                    }
                    val base = tones.surface3
                    val color = when (level) {
                        1 -> lerp(base, Emerald, 0.26f)
                        2 -> lerp(base, Emerald, 0.5f)
                        3 -> lerp(base, Emerald, 0.74f)
                        4 -> Emerald
                        else -> base
                    }
                    Box(
                        Modifier
                            .size(13.dp)
                            .clip(RoundedCornerShape(3.5.dp))
                            .background(color)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Row(
            modifier = Modifier.padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = tones.faint)
            Spacer(Modifier.width(6.dp))
            listOf(
                tones.surface3,
                lerp(tones.surface3, Emerald, 0.26f),
                lerp(tones.surface3, Emerald, 0.5f),
                lerp(tones.surface3, Emerald, 0.74f),
                Emerald
            ).forEach {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(it)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text("More", style = MaterialTheme.typography.labelSmall, color = tones.faint)
        }
    }
}

private fun lerp(a: Color, b: Color, t: Float): Color = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t
)

/* ------------------------------------------------------------------ */
/*  Buttons                                                            */
/* ------------------------------------------------------------------ */

enum class BtnStyle { Primary, Ghost, Soft, Danger, White, HeroGhost, Dark }

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: BtnStyle = BtnStyle.Primary,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    small: Boolean = false
) {
    val height = if (small) 32.dp else 40.dp
    val radius = RoundedCornerShape(if (small) 9.dp else 11.dp)
    val fg: Color
    val bg: Brush
    var borderColor: Color? = null

    when (style) {
        BtnStyle.Primary -> {
            fg = Color.White
            bg = Brush.verticalGradient(listOf(Color(0xFF2E96EB), Color(0xFF1B7BCF)))
        }
        BtnStyle.Ghost -> {
            fg = MaterialTheme.colorScheme.onSurface
            bg = Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surface)
            )
            borderColor = tones.lineStrong
        }
        BtnStyle.Soft -> {
            fg = MaterialTheme.colorScheme.primary
            bg = Brush.verticalGradient(
                listOf(Blue.copy(alpha = 0.12f), Blue.copy(alpha = 0.12f))
            )
        }
        BtnStyle.Danger -> {
            fg = Rose
            bg = Brush.verticalGradient(
                listOf(Rose.copy(alpha = 0.12f), Rose.copy(alpha = 0.12f))
            )
        }
        BtnStyle.White -> {
            fg = Color(0xFF0B1D33)
            bg = Brush.verticalGradient(listOf(Color.White, Color(0xFFEAF2FF)))
        }
        BtnStyle.HeroGhost -> {
            fg = Color.White
            bg = Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.10f))
            )
            borderColor = Color.White.copy(alpha = 0.22f)
        }
        BtnStyle.Dark -> {
            fg = MaterialTheme.colorScheme.background
            bg = Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.onSurface, MaterialTheme.colorScheme.onSurface)
            )
        }
    }

    Row(
        modifier = modifier
            .height(height)
            .clip(radius)
            .background(bg)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, radius) else Modifier)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = if (small) 11.dp else 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (small) 14.dp else 16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = if (small) 12.sp else 13.5.sp),
            color = fg,
            maxLines = 1
        )
    }
}

@Composable
fun IconBtn(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color? = null,
    badge: Int = 0,
    description: String? = null
) {
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = tint ?: tones.mutedOrMuted(),
            modifier = Modifier.size(19.dp)
        )
        if (badge > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .clip(CircleShape)
                    .background(Rose)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    if (badge > 9) "9+" else "$badge",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                    color = Color.White
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Rows, empty & loading states                                       */
/* ------------------------------------------------------------------ */

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading?.let {
            it()
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelMedium,
                    color = tones.faint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        trailing?.let {
            Spacer(Modifier.width(10.dp))
            it()
        } ?: Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = tones.faint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun DividerLine(modifier: Modifier = Modifier) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(tones.line)
            .then(modifier)
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tones.surface3),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tones.faint, modifier = Modifier.size(24.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            body,
            style = MaterialTheme.typography.bodySmall,
            color = tones.mutedOrMuted(),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (actionLabel != null && onAction != null) {
            AppButton(
                actionLabel,
                onAction,
                modifier = Modifier.padding(top = 12.dp),
                small = true
            )
        }
    }
}

@Composable
fun LoadingBlock(message: String = "Loading…", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.5.dp)
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = tones.mutedOrMuted(),
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
fun ErrorBlock(message: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Rose.copy(alpha = 0.10f))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Close, contentDescription = null, tint = Rose, modifier = Modifier.size(16.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodySmall,
            color = Rose,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
        )
        if (onRetry != null) {
            AppButton("Retry", onRetry, small = true, style = BtnStyle.Soft, icon = Icons.Filled.Refresh)
        }
    }
}

@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    tone: ComposeColor = Emerald,
    icon: ImageVector = Icons.Filled.Check
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tone.copy(alpha = 0.10f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(14.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = tone,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Form controls                                                      */
/* ------------------------------------------------------------------ */

@Composable
fun AppField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
    hint: String? = null
) {
    Column(modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            placeholder = placeholder?.let {
                { Text(it, style = MaterialTheme.typography.bodyMedium, color = tones.faint) }
            },
            minLines = minLines,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            singleLine = minLines == 1,
            shape = RoundedCornerShape(11.dp),
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            trailingIcon = trailing,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = tones.lineStrong,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                cursorColor = MaterialTheme.colorScheme.primary
            )
        )
        hint?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Avatars                                                            */
/* ------------------------------------------------------------------ */

private val avatarPalettes = listOf(
    listOf(Color(0xFF2E9BF0), Color(0xFF1360B4)),
    listOf(Color(0xFF0EA47A), Color(0xFF0A7157)),
    listOf(Color(0xFF7C5CE0), Color(0xFF5738B5)),
    listOf(Color(0xFFE08A0B), Color(0xFFB06A05)),
    listOf(Color(0xFFE0486B), Color(0xFFB22B4C))
)

fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "?" }

@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    val palette = avatarPalettes[(name.hashCode().let { if (it < 0) -it else it }) % avatarPalettes.size]
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.31f))
            .background(Brush.linearGradient(palette)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initialsOf(name),
            color = Color.White,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = (size.value * 0.34f).sp),
            fontWeight = FontWeight.ExtraBold
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Quiz option rows                                                   */
/* ------------------------------------------------------------------ */

enum class OptionState { Idle, Selected, Correct, Wrong, Dimmed }

@Composable
fun OptionRow(
    letter: String,
    text: String,
    state: OptionState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val borderColor = when (state) {
        OptionState.Correct -> Emerald
        OptionState.Wrong -> Rose
        OptionState.Selected -> MaterialTheme.colorScheme.primary
        OptionState.Dimmed -> tones.line
        OptionState.Idle -> tones.lineStrong
    }
    val bg = when (state) {
        OptionState.Correct -> Emerald.copy(alpha = 0.10f)
        OptionState.Wrong -> Rose.copy(alpha = 0.10f)
        OptionState.Selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.07f)
        else -> MaterialTheme.colorScheme.surface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (state == OptionState.Dimmed) 0.5f else 1f)
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(1.2.dp, borderColor, RoundedCornerShape(13.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    when (state) {
                        OptionState.Correct -> Emerald
                        OptionState.Wrong -> Rose
                        OptionState.Selected -> MaterialTheme.colorScheme.primary
                        else -> tones.surface3
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                letter,
                style = MaterialTheme.typography.labelLarge,
                color = when (state) {
                    OptionState.Correct, OptionState.Wrong, OptionState.Selected -> Color.White
                    else -> tones.mutedOrMuted()
                }
            )
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            modifier = Modifier.weight(1f).padding(horizontal = 11.dp)
        )
        when (state) {
            OptionState.Correct -> Icon(Icons.Filled.Check, contentDescription = null, tint = Emerald, modifier = Modifier.size(18.dp))
            OptionState.Wrong -> Icon(Icons.Filled.Close, contentDescription = null, tint = Rose, modifier = Modifier.size(18.dp))
            else -> {}
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Misc                                                               */
/* ------------------------------------------------------------------ */

@Composable
fun BackHeader(title: String, onBack: () -> Unit, subtitle: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = tones.mutedOrMuted(),
                modifier = Modifier.size(20.dp)
            )
        }
        Column(Modifier.padding(start = 4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.labelSmall, color = tones.faint)
            }
        }
    }
}

@Composable
fun PairRow(left: String, right: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(left, style = MaterialTheme.typography.bodySmall, color = tones.mutedOrMuted(), modifier = Modifier.weight(1f))
        Text(right, style = MaterialTheme.typography.titleSmall)
    }
}

/** Text colour helper so components stay readable on both themes. */
@Composable
fun com.nctb.learn.ui.theme.AppTones.mutedOrMuted(): Color =
    if (isDark) Color(0xFF8B97AA) else Color(0xFF6A7688)

@Composable
fun ScreenPadding(content: PaddingValues) = Spacer(Modifier.height(0.dp))

object Spacing {
    val page: Dp = 16.dp
    val gap: Dp = 14.dp
}

@Composable
fun PageSpacer(height: Dp = 14.dp) {
    Spacer(Modifier.height(height))
}
