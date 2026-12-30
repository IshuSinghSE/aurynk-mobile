/*
 * SPDX-License-Identifier: GPL-2.0-only OR GPL-3.0-only
 */

package org.kde.kdeconnect.ui.aurynk

import android.app.Activity
import android.os.Build
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.kde.kdeconnect.ui.compose.components.Aurynk
import org.kde.kdeconnect.ui.compose.components.aurynkBackground
import org.kde.kdeconnect_tp.R

/** Covers the activity with the opening animation, then takes itself away. */
@RequiresApi(Build.VERSION_CODES.N)
fun Activity.showSplash() {
    val view = ComposeView(this)
    view.setContent { Splash { (view.parent as? ViewGroup)?.removeView(view) } }
    addContentView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
}

@Composable
private fun Splash(onDone: () -> Unit) {
    val tile = remember { Animatable(0f) }
    val phones = remember { Animatable(0f) }
    val rings = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val leave = remember { Animatable(0f) }
    val ease = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { tile.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessLow)) }
            launch { delay(180); phones.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow)) }
            launch { delay(320); rings.animateTo(1f, tween(1000, easing = ease)) }
            launch { delay(420); name.animateTo(1f, tween(500, easing = ease)) }
        }
        leave.animateTo(1f, tween(350, easing = ease))
        onDone()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - leave.value }
            .aurynkBackground(Aurynk.Blue)
            // Nothing underneath can be tapped while this is showing
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(3) { i ->
                val t = (rings.value * 1.6f - i * 0.3f).coerceIn(0f, 1f)
                if (t > 0f) drawCircle(Aurynk.Blue.copy(alpha = 0.35f * (1f - t)), (70 + 130 * t).dp.toPx(), style = Stroke(1.5.dp.toPx()))
            }
        }
        Box(
            Modifier
                .size(132.dp)
                .graphicsLayer {
                    val s = (0.6f + 0.4f * tile.value) * (1f + 0.12f * leave.value)
                    scaleX = s
                    scaleY = s
                    alpha = tile.value.coerceIn(0f, 1f)
                }
                .clip(RoundedCornerShape(32.dp)),
        ) {
            // Launchers show only the middle two thirds of these layers, so zoom in the same way
            Box(Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }) {
                // Both phones start in the middle and slide apart into the icon
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize())
                Image(painterResource(R.drawable.ic_splash_phone_back), null, Modifier.fillMaxSize().graphicsLayer {
                    translationX = (1f - phones.value) * 8.dp.toPx() * 1.2f
                    translationY = (1f - phones.value) * 6.dp.toPx() * 1.2f
                    alpha = phones.value.coerceIn(0f, 1f)
                })
                Image(painterResource(R.drawable.ic_splash_phone_front), null, Modifier.fillMaxSize().graphicsLayer {
                    translationX = -(1f - phones.value) * 8.dp.toPx() * 1.2f
                    translationY = (1f - phones.value) * 14.dp.toPx()
                })
            }
        }
        Text(
            "Aurynk",
            color = Aurynk.Text,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.offset(y = 112.dp).graphicsLayer {
                alpha = name.value
                translationY = (1f - name.value) * 14.dp.toPx()
            },
        )
    }
}
