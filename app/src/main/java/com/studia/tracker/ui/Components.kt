package com.studia.tracker.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.studia.tracker.data.TimeUtil
import com.studia.tracker.ui.theme.Palette

@Composable
fun Modifier.press(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    color: Color = Palette.Paper,
    radius: Dp = 28.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .clip(shape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(20.dp),
        content = content,
    )
}

@Composable
fun CircleIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    background: Color = Palette.Paper,
    tint: Color = Palette.Ink,
    size: Dp = 46.dp,
    rotate: Float = 0f,
    onClick: (() -> Unit)? = null,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.46f).rotate(rotate))
    }
}

/** The indigo "↗" circle from the design. */
@Composable
fun ArrowCircle(onClick: () -> Unit, modifier: Modifier = Modifier, dark: Boolean = false, contentDescription: String = "More") {
    CircleIcon(
        Icons.AutoMirrored.Rounded.ArrowForward, contentDescription, modifier,
        background = if (dark) Palette.Ink else Palette.Indigo, tint = Color.White, size = 44.dp, rotate = -45f, onClick = onClick,
    )
}

enum class PillStyle { Dark, Light, Accent, Glass, Outline }

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    style: PillStyle = PillStyle.Dark,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
) {
    val (bg, fg) = when (style) {
        PillStyle.Dark -> Palette.Ink to Color.White
        PillStyle.Light -> Palette.Chip to Palette.Ink
        PillStyle.Accent -> Palette.Indigo to Color.White
        PillStyle.Glass -> Palette.Glass to Palette.Ink
        PillStyle.Outline -> Color.Transparent to Palette.Ink
    }
    Row(
        modifier
            .height(height)
            .clip(CircleShape)
            .background(bg)
            .then(if (style == PillStyle.Outline) Modifier.border(1.dp, Color(0xFFD9D8E4), CircleShape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier, textColor: Color = Palette.Ink) {
    Text(
        text,
        modifier
            .clip(CircleShape)
            .background(color)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        style = MaterialTheme.typography.labelMedium,
        color = textColor,
    )
}

/** Frosted tile with a soft wave, as on the home screen of the design. */
@Composable
fun StatTile(
    icon: ImageVector,
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    color: Color = Palette.Glass,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier
            .height(118.dp)
            .clip(shape)
            .background(color)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = Path().apply {
                moveTo(size.width * 0.35f, size.height)
                cubicTo(size.width * 0.55f, size.height * 0.55f, size.width * 0.8f, size.height * 0.95f, size.width, size.height * 0.35f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(p, Color.White.copy(alpha = 0.22f))
            drawCircle(Color.White.copy(alpha = 0.16f), radius = size.width * 0.32f, center = Offset(size.width * 1.02f, size.height * 0.05f))
        }
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircleIcon(icon, null, size = 32.dp, tint = Palette.Indigo)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = Palette.Ink)
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Normal), color = Palette.Ink)
                Spacer(Modifier.width(6.dp))
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted, modifier = Modifier.padding(bottom = 6.dp))
            }
        }
    }
}

/** A vertical day pill: "Mon / 20" with the selected date as a black dot, like the progress screen. */
@Composable
fun DayPill(
    top: String,
    number: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    dot: Color? = null,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (selected) Palette.Paper else Palette.Glass, label = "pill")
    Column(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .press(onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(top, style = MaterialTheme.typography.labelMedium, color = if (selected) Palette.Ink else Palette.Muted)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (selected) Palette.Ink else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Text(number, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else Palette.Ink)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.size(5.dp).clip(CircleShape).background(dot ?: Color.Transparent))
    }
}

/** Rounded bar; striped when not highlighted (the progress chart style). */
@Composable
fun StudyBar(fraction: Float, highlighted: Boolean, modifier: Modifier = Modifier) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), spring(dampingRatio = 0.7f, stiffness = 200f), label = "bar")
    Canvas(modifier) {
        val w = size.width
        val minH = w // an empty day still shows a little capsule
        val h = (minH + (size.height - minH) * f)
        val top = size.height - h
        val r = CornerRadius(w / 2, w / 2)
        if (highlighted) {
            drawRoundRect(Palette.Indigo, topLeft = Offset(0f, top), size = Size(w, h), cornerRadius = r)
        } else {
            drawRoundRect(Color.White.copy(alpha = 0.55f), topLeft = Offset(0f, top), size = Size(w, h), cornerRadius = r)
            val clip = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, top, w, size.height, r))
            }
            clipPath(clip) {
                val step = 9.dp.toPx()
                var x = -h
                while (x < w + h) {
                    drawLine(Palette.Ink.copy(alpha = 0.45f), Offset(x, size.height), Offset(x + h, top), strokeWidth = 1.2.dp.toPx())
                    x += step
                }
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(action, style = MaterialTheme.typography.labelLarge, color = Palette.Ink, modifier = Modifier.press(onAction).padding(4.dp))
        }
    }
}

/** A tappable time box that opens a clock picker. */
@Composable
fun TimeBox(label: String, minutes: Int, modifier: Modifier = Modifier, onPick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Palette.Mist)
            .clickable(onClick = onPick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Palette.Muted)
        Spacer(Modifier.height(2.dp))
        Text(TimeUtil.clock(minutes), style = MaterialTheme.typography.headlineSmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(title: String, initial: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    val state = rememberTimePickerState(initialHour = initial / 60 % 24, initialMinute = initial % 60, is24Hour = false)
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(32.dp), color = Palette.Paper) {
            Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(20.dp))
                TimePicker(
                    state = state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = Palette.LavenderSoft,
                        selectorColor = Palette.Indigo,
                        timeSelectorSelectedContainerColor = Palette.Lavender,
                        timeSelectorUnselectedContainerColor = Palette.Mist,
                        periodSelectorSelectedContainerColor = Palette.Blush,
                        periodSelectorBorderColor = Color(0xFFD9D8E4),
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = Palette.Muted) }
                    Spacer(Modifier.width(8.dp))
                    Pill("Set time", onClick = { onConfirm(state.hour * 60 + state.minute) })
                }
            }
        }
    }
}

@Composable
fun EmptyCard(emoji: String, title: String, body: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    AppCard(modifier.fillMaxWidth()) {
        Text(emoji, fontSize = 34.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Pill(action, onClick = onAction)
        }
    }
}

@Composable
fun RowScope.Weighted(content: @Composable () -> Unit) = Box(Modifier.weight(1f)) { content() }

@Composable
fun CenteredText(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium, color = Palette.Muted)
