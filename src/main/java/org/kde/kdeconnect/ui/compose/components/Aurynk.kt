/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.compose.components

import androidx.compose.foundation.layout.width
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer
import org.kde.kdeconnect_tp.R
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Aurynk {
    val Blue = Color(0xFF7896FF)
    val Green = Color(0xFF50DC82)
    val Red = Color(0xFFFF6060)
    /** For what can't be undone, such as Unpair: softer than [Red], which is for warnings. */
    val Crimson = Color(0xFFFF8A94)
    val Amber = Color(0xFFFFB040)
    val Text = Color(0xFFF5F5F7)
    val SubText = Color(0xFFB9BCC9)
    val Fill = Color(0x17FFFFFF)
    val Base = Color(0xFF0C0D18)
}

/** The dark backdrop with a glow in the colour of what is going on. */
fun Modifier.aurynkBackground(tint: Color): Modifier = background(Aurynk.Base).drawBehind {
    fun glow(color: Color, x: Float, y: Float) = drawRect(
        Brush.radialGradient(
            listOf(color, Color.Transparent),
            center = Offset(size.width * x, size.height * y),
            radius = size.width * 0.9f,
        )
    )
    glow(tint.copy(alpha = 0.28f), 0.8f, 0.22f)
    glow(Color(0x475A46AA), 0f, 0f)
    glow(Color(0x47286E82), 0.6f, 1f)
}

/** The round illustration. Its rings pulse only while something is in progress. */
@Composable
fun Orb(icon: Int, tint: Color, pulse: Boolean = false, modifier: Modifier = Modifier, shake: Boolean = false) {
    val resolver = LocalContext.current.contentResolver
    val motion = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    val time = if (pulse && motion) {
        val t by rememberInfiniteTransition(label = "orb").animateFloat(
            0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "ring"
        )
        t
    } else null
    val easeOut = CubicBezierEasing(0f, 0f, 0.58f, 1f)
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val k = when {
        screenHeight < 480 -> 0.62f
        screenHeight < 680 -> 0.8f
        else -> 1f
    }

    Box(modifier = modifier.fillMaxWidth().heightIn(min = 268.dp * k).rise(0).shake(shake), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(268.dp * k)) {
            listOf(144.dp to 0.45f, 188.dp to 0.24f, 236.dp to 0.12f).forEachIndexed { i, (diameter, alpha) ->
                var scale = 1f
                var strength = 1f
                if (time != null) {
                    val at = easeOut.transform((time - i * 0.18f + 1f) % 1f)
                    scale = 0.86f + 0.22f * at
                    strength = 1f - 0.8f * kotlin.math.abs(2f * at - 1f)
                }
                drawCircle(tint.copy(alpha = alpha * strength), diameter.toPx() * k / 2 * scale, style = Stroke(1.dp.toPx()))
            }
        }
        Box(
            modifier = Modifier
                .size(108.dp * k)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.75f), tint.copy(alpha = 0.22f))))
                .border(1.dp, Color(0x47FFFFFF), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), contentDescription = null, tint = Color.White, modifier = Modifier.size(44.dp * k))
        }
    }
}

@Composable
fun Headline(title: String, subtitle: String, extra: (@Composable () -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().rise(1), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.fillMaxWidth(), color = Aurynk.Text, fontSize = 28.sp, lineHeight = 34.sp,
            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(subtitle, Modifier.weight(1f, fill = false), color = Aurynk.SubText, fontSize = 15.sp, lineHeight = 22.sp,
                textAlign = TextAlign.Center)
            extra?.invoke()
        }
    }
}

@Composable
fun PillButton(label: String, onClick: () -> Unit, primary: Boolean = false, danger: Boolean = false) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).rise(3).pressScale(interaction, 0.97f),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = when {
                danger -> Aurynk.Crimson.copy(alpha = 0.16f)
                primary -> Color.White
                else -> Aurynk.Fill
            },
            contentColor = when {
                danger -> Aurynk.Crimson
                primary -> Color(0xFF0B0B14)
                else -> Aurynk.Text
            },
        ),
    ) {
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text.uppercase(), Modifier.padding(top = 12.dp, bottom = 4.dp), color = Aurynk.SubText,
        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
}

/** A row's title, with a small badge while the feature is still being tried out. */
@Composable
private fun RowTitle(title: String, beta: Boolean, color: Color = Aurynk.Text) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.weight(1f, fill = false), color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (beta) Text(
            "BETA",
            Modifier.border(1.dp, Aurynk.SubText.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 1.dp),
            color = Aurynk.SubText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp,
        )
    }
}

/** True for rows inside a [GlassCard], which then draws their background. */
private val LocalInCard = compositionLocalOf { false }

/** One rounded card around the rows of a section. */
@Composable
fun GlassCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().rise(2).clip(RoundedCornerShape(16.dp)).background(Aurynk.Fill)) {
        CompositionLocalProvider(LocalInCard provides true) { content() }
    }
}

/** A row with an icon: on its own for a warning, or one of the rows of a [GlassCard]. */
@Composable
fun GlassRow(
    icon: Int,
    title: String,
    subtitle: String? = null,
    tint: Color? = null,
    beta: Boolean = false,
    chevron: Boolean = true,
    color: Color = Aurynk.Text,
    onClick: (() -> Unit)? = null,
) {
    val inCard = LocalInCard.current
    val shape = RoundedCornerShape(if (inCard) 0.dp else 16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (inCard) Modifier else Modifier.rise(2))
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(tint?.copy(alpha = 0.14f) ?: if (inCard) Color.Transparent else Aurynk.Fill)
            .then(if (tint != null) Modifier.border(1.dp, tint.copy(alpha = 0.45f), shape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            RowTitle(title, beta, color)
            if (subtitle != null) Text(subtitle, color = Aurynk.SubText, fontSize = 13.sp, lineHeight = 18.sp)
        }
        // Only rows that lead somewhere, and are not warnings, point onwards
        if (chevron && onClick != null && tint == null) Text("›", Modifier.clearAndSetSemantics {}, color = Aurynk.SubText, fontSize = 20.sp)
    }
}

/** Side by side when the screen is wider than tall and there is room for two halves. */
fun isWide(width: Dp, height: Dp) = width > height && width >= 560.dp

/**
 * A full screen: [top] bar, the [hero] (illustration and words), then the [actions].
 * Stacked in portrait, side by side in landscape. Each part scrolls when it is too short, and
 * nothing stretches across a tablet.
 */
@Composable
fun ScreenColumn(
    tint: Color,
    top: @Composable () -> Unit = {},
    hero: @Composable ColumnScope.() -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().aurynkBackground(tint).safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (isWide(maxWidth, maxHeight)) {
                Column(
                    Modifier.align(Alignment.TopCenter).widthIn(max = 1000.dp).fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                ) {
                    top()
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Pane(Modifier.weight(1f), Alignment.Top, hero)
                        Pane(Modifier.weight(1f), Alignment.Top, actions)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .verticalScroll(rememberScrollState())
                        .widthIn(max = 520.dp)
                        .heightIn(min = maxHeight)
                        .height(IntrinsicSize.Max)
                        .padding(horizontal = 26.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    top()
                    hero()
                    actions()
                }
            }
        }
    }
}

/** Half of a landscape screen: placed by [align] when its content is short, scrolling when it is long. */
@Composable
private fun Pane(modifier: Modifier, align: Alignment.Vertical, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight).height(IntrinsicSize.Max).padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, align),
            content = content,
        )
    }
}

@Composable
fun CircleButton(icon: Int, label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.size(44.dp).pressScale(interaction, 0.9f).clip(CircleShape).background(Aurynk.Fill)
            .clickable(interaction, LocalIndication.current, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = label, tint = Aurynk.Text, modifier = Modifier.size(22.dp))
    }
}

/** The only header: an optional back button, a title if the screen needs one, and actions. */
@Composable
fun TopBar(onBack: (() -> Unit)? = null, title: String = "", onGear: (() -> Unit)? = null,
           onDevices: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (onBack != null) CircleButton(R.drawable.ic_aurynk_back, "Back", onBack)
        if (onDevices != null) CircleButton(R.drawable.ic_aurynk_devices, "Computers", onDevices)
        Text(title, Modifier.weight(1f), color = Aurynk.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (onGear != null) CircleButton(R.drawable.ic_settings_white_32dp, "Settings", onGear)
    }
}

/** A row with a switch. [shape] lets neighbouring rows join into one card. */
@Composable
fun SwitchRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    shape: Shape = RoundedCornerShape(16.dp),
    leading: (@Composable () -> Unit)? = null,
    beta: Boolean = false,
    onChange: (Boolean) -> Unit,
) {
    val inCard = LocalInCard.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        // The whole row is the switch, so screen readers announce one control with its state
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(if (inCard) RectangleShape else shape)
            .background(if (inCard) Color.Transparent else Aurynk.Fill)
            .toggleable(checked, interaction, LocalIndication.current, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            RowTitle(title, beta)
            if (subtitle != null) Text(subtitle, color = Aurynk.SubText, fontSize = 13.sp, lineHeight = 18.sp)
        }
        AurynkSwitch(checked, pressed)
    }
}

/**
 * A switch with an Apple blue gradient track and a white knob that springs across and stretches
 * while pressed. It only draws; the row around it takes the taps.
 */
@Composable
private fun AurynkSwitch(checked: Boolean, pressed: Boolean) {
    val on by animateFloatAsState(if (checked) 1f else 0f, tween(220), label = "trackOn")
    val width by animateDpAsState(if (pressed) 28.dp else 24.dp, tween(180), label = "knobWidth")
    val at by animateFloatAsState(
        if (checked) 1f else 0f, tween(280, easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)), label = "knobAt"
    )
    Box(Modifier.size(50.dp, 30.dp).clip(CircleShape).background(Color(0xFF62626E))) {
        // The blue fades in over the grey track
        Box(
            Modifier.matchParentSize().graphicsLayer { alpha = on }
                .background(Brush.linearGradient(listOf(Color(0xFF0A84FF), Color(0xFF0066FF))))
        )
        Box(
            Modifier.padding(3.dp).offset { IntOffset(((44.dp - width).toPx() * at).roundToInt(), 0) }
                .size(width, 24.dp)
                .shadow(3.dp, CircleShape)
                .background(Color.White, CircleShape)
        )
    }
}

/**
 * A battery filled to [charge] percent and coloured by how much is left, with the number beside it.
 * A bolt marks charging.
 */
@Composable
fun BatteryLevel(charge: Int, charging: Boolean) {
    val level = charge.coerceIn(0, 100)
    val color = when {
        level <= 20 -> Aurynk.Red
        level <= 50 -> Aurynk.Amber
        level <= 80 -> Color(0xFFB4E05A)
        else -> Aurynk.Green
    }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fill by animateFloatAsState(if (shown) level.toFloat() else 0f, tween(700, delayMillis = 150), label = "battery")
    val spoken = "Battery $level percent" + if (charging) ", charging" else ""
    Row(
        Modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(26.dp, 13.dp)) {
            val line = 1.3.dp.toPx()
            val body = Size(size.width - 3.dp.toPx(), size.height)
            drawRoundRect(
                Aurynk.Text.copy(alpha = 0.55f), Offset(line / 2, line / 2), Size(body.width - line, body.height - line),
                CornerRadius(3.5.dp.toPx()), style = Stroke(line),
            )
            drawRoundRect(
                Aurynk.Text.copy(alpha = 0.55f), Offset(body.width + 1.dp.toPx(), size.height * 0.3f),
                Size(2.dp.toPx(), size.height * 0.4f), CornerRadius(1.dp.toPx()),
            )
            val gap = 2.5.dp.toPx()
            val full = body.width - 2 * gap
            if (level > 0) drawRoundRect(
                color, Offset(gap, gap), Size(maxOf(full * fill / 100f, 2.dp.toPx()), body.height - 2 * gap),
                CornerRadius(1.5.dp.toPx()),
            )
            if (charging) {
                val w = body.width
                val h = size.height
                val bolt = Path().apply {
                    moveTo(w * 0.58f, -h * 0.12f); lineTo(w * 0.34f, h * 0.56f); lineTo(w * 0.49f, h * 0.56f)
                    lineTo(w * 0.42f, h * 1.12f); lineTo(w * 0.66f, h * 0.44f); lineTo(w * 0.51f, h * 0.44f); close()
                }
                drawPath(bolt, Aurynk.Base, style = Stroke(2.dp.toPx()))
                drawPath(bolt, Color.White)
            }
        }
        Text("$level%", color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Sinks a little while held, so a button answers the finger before anything happens. */
@Composable
private fun Modifier.pressScale(interaction: MutableInteractionSource, to: Float): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) to else 1f, tween(120), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

/** Slides up and fades in the first time it appears, a little after the things above it. */
@Composable
fun Modifier.rise(order: Int): Modifier {
    var shown by rememberSaveable { mutableStateOf(false) }
    val amount = remember { Animatable(if (shown) 1f else 0f) }
    LaunchedEffect(Unit) {
        shown = true
        amount.animateTo(1f, tween(600, delayMillis = order * 70, easing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)))
    }
    return graphicsLayer {
        alpha = amount.value
        translationY = (1f - amount.value) * 14.dp.toPx()
    }
}

/** A short side to side shake, for failures. */
@Composable
fun Modifier.shake(active: Boolean): Modifier {
    val offset = remember { Animatable(0f) }
    LaunchedEffect(active) {
        if (active) offset.animateTo(0f, keyframes {
            durationMillis = 500
            -9f at 100
            7f at 200
            -4f at 300
            2f at 400
        })
    }
    return graphicsLayer { translationX = offset.value.dp.toPx() }
}

/** A text box in the same rounded style as the rows. */
@Composable
fun GlassField(value: String, label: String, onChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().rise(2),
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Aurynk.Fill,
            unfocusedContainerColor = Aurynk.Fill,
            focusedTextColor = Aurynk.Text,
            unfocusedTextColor = Aurynk.Text,
            focusedLabelColor = Aurynk.Blue,
            unfocusedLabelColor = Aurynk.SubText,
            cursorColor = Aurynk.Blue,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}
