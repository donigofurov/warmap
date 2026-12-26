package com.warmap.shared.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.warmap.shared.model.PriorityKey
import com.warmap.shared.model.SwatchPalette
import com.warmap.shared.ui.theme.LocalWarMapPalette
import com.warmap.shared.util.monthShortUpper
import com.warmap.shared.util.plusDaysCompat
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.painterResource
import warmap.shared.generated.resources.Res
import warmap.shared.generated.resources.roman_helmet_logo
import kotlin.math.roundToInt

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    bgColor: Color? = null,
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val pal = LocalWarMapPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .shadow(elevation = if (pal.isDark) 6.dp else 3.dp, shape = shape, clip = false)
            .clip(shape)
            .background(bgColor ?: pal.paper)
            .border(1.dp, borderColor ?: pal.bentoBorder, shape),
        content = content
    )
}

@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: String? = null,
    mono: Boolean = false
) {
    val pal = LocalWarMapPalette.current
    val shape = CircleShape
    Row(
        modifier = modifier
            .clip(shape)
            .background(pal.glassBg)
            .border(1.dp, pal.glassBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (leading != null) {
            Text(leading, color = pal.fg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            text = text,
            color = pal.fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default
        )
    }
}

@Composable
fun RomanHelmetLogo(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "helmetFloat")
    val dy by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "helmetDy"
    )
    Image(
        painter = painterResource(Res.drawable.roman_helmet_logo),
        contentDescription = "War Map",
        contentScale = ContentScale.Fit,
        modifier = modifier
            .size(size)
            .offset { IntOffset(0, dy.roundToInt()) }
    )
}

@Composable
fun PriorityKeyChip(
    key: PriorityKey,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    onDelete: (() -> Unit)? = null
) {
    val pal = LocalWarMapPalette.current
    val shape = CircleShape
    val bgBrush = if (filled) {
        Brush.verticalGradient(listOf(key.hex.copy(alpha = 0.92f), key.hex))
    } else {
        Brush.verticalGradient(listOf(pal.paper, pal.paper))
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, if (filled) key.borderColor else pal.bentoBorder, shape)
            .clickable(onClick = onClick)
            .padding(
                start = 10.dp,
                end = if (onDelete != null) 6.dp else 10.dp,
                top = 5.dp,
                bottom = 5.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!filled) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(key.hex))
        }
        Text(
            text = key.name,
            color = if (filled) key.inkColor else pal.fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        if (onDelete != null) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.25f))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Text("×", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
fun SwipeableDateBar(
    onStep: (Int) -> Unit,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null,
    contentKey: Any? = Unit,
    content: @Composable RowScope.() -> Unit
) {
    var dragPx by remember { mutableFloatStateOf(0f) }
    var lastDir by remember { mutableIntStateOf(1) }
    val shape = RoundedCornerShape(18.dp)
    val triggerStep: (Int) -> Unit = { delta ->
        lastDir = if (delta >= 0) 1 else -1
        onStep(delta)
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = dragPx * 0.22f }
            .shadow(4.dp, shape)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .pointerInput(onStep) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragPx <= -45f) triggerStep(1) else if (dragPx >= 45f) triggerStep(-1)
                        dragPx = 0f
                    },
                    onDragCancel = { dragPx = 0f },
                    onHorizontalDrag = { change, amount ->
                        change.consume()
                        dragPx = (dragPx + amount).coerceIn(-120f, 120f)
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavStepArrow("‹") { triggerStep(-1) }
            AnimatedContent(
                targetState = contentKey,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                transitionSpec = {
                    val dir = lastDir
                    (slideInHorizontally(tween(240)) { dir * it / 2 } + fadeIn(tween(180)))
                        .togetherWith(slideOutHorizontally(tween(200)) { -dir * it / 2 } + fadeOut(tween(140)))
                },
                label = "dateBarSlide"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    content = content
                )
            }
            NavStepArrow("›") { triggerStep(1) }
        }
        if (progressFraction != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(2.5.dp)
                        .background(Color.White)
                )
            }
        }
    }
}

@Composable
private fun NavStepArrow(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RollToDateTray(
    visible: Boolean,
    selectedCount: Int,
    baseDate: LocalDate,
    onRollTo: (LocalDate) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = LocalWarMapPalette.current
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(200)),
        exit = slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(140))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xDE181614))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "$selectedCount selected — Roll to:",
                    color = pal.accentSky,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "✕",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF2A2A38))
                        .clickable(onClick = onClear)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(1, 2, 3).forEach { offset ->
                    val target = baseDate.plusDaysCompat(offset)
                    val mon = monthShortUpper(target.monthNumber)
                    val label = if (offset == 1) "→ Tomorrow ($mon ${target.dayOfMonth})" else "$mon ${target.dayOfMonth}"
                    Text(
                        label,
                        color = if (offset == 1) Color(0xFF111115) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (offset == 1) Color.White else Color(0xFF2A2A38))
                            .clickable { onRollTo(target) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeyEditorForm(
    name: String,
    onNameChange: (String) -> Unit,
    draftColor: Color,
    onColorChange: (Color) -> Unit,
    submitLabel: String,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    darkSurface: Boolean = false
) {
    val pal = LocalWarMapPalette.current
    val fg = if (darkSurface) Color.White else pal.fg
    val fieldBg = if (darkSurface) Color.White.copy(alpha = 0.08f) else pal.bg
    val fieldBd = if (darkSurface) Color.White.copy(alpha = 0.2f) else pal.bentoBorder

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(draftColor)
                    .border(1.dp, fieldBd, CircleShape)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(fieldBg)
                    .border(1.dp, fieldBd, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                if (name.isEmpty()) {
                    Text("Task / priority name...", color = pal.muted, fontSize = 12.sp)
                }
                BasicTextField(
                    value = name,
                    onValueChange = { if (it.length <= 26) onNameChange(it) },
                    singleLine = true,
                    textStyle = TextStyle(color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    cursorBrush = SolidColor(fg),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SwatchPalette.forEach { swatch ->
                val active = swatch == draftColor
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(if (active) 2.dp else 1.dp, if (active) fg else Color.Transparent, CircleShape)
                        .clickable { onColorChange(swatch) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Cancel",
                color = pal.muted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
            Text(
                submitLabel,
                color = pal.ctaFg,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(pal.ctaBg)
                    .clickable(onClick = onSubmit)
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}
