package dev.builderapp

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.*

private val dockPages = listOf(Page.Home, Page.Projects, Page.Build, Page.Tools)

internal fun snapIndex(position: Float, velocity: Float): Int =
    (position + (velocity * .083f).coerceIn(-.76f, .76f)).roundToInt().coerceIn(0, 3)

internal fun magneticPosition(raw: Float): Float {
    val inside = raw.coerceIn(0f, 3f)
    val resistance = .13f * tanh(raw - inside)
    return inside - .042f * sin(inside * 2 * PI).toFloat() + resistance
}

private class Motion(initial: Float) {
    var x by mutableFloatStateOf(initial)
    var speed by mutableFloatStateOf(0f)
    var held by mutableStateOf(false)
    var release by mutableIntStateOf(0)
    var target by mutableIntStateOf(initial.toInt())
    var raw = initial
    var tick = initial.toInt()
    val tracker = VelocityTracker()

    suspend fun settle(reduced: Boolean) {
        if (!held) {
            if (!reduced) {
                val spring = Animatable(x, visibilityThreshold = .001f)
                spring.animateTo(target.toFloat(), SpringSpec(dampingRatio = .73f, stiffness = 440f),
                    initialVelocity = speed.coerceIn(-7f, 7f)) {
                    if (!held) {
                        x = value.coerceIn(-.13f, 3.13f)
                        speed = velocity
                    }
                }
            }
            if (!held) { x = target.toFloat(); speed = 0f }
        }
    }
}

@Composable fun LiquidDock(page: Page, backdrop: Backdrop?, modifier: Modifier, navigate: (Page) -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val reduced = LocalStill.current || remember(resolver) {
        android.provider.Settings.Global.getFloat(resolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val view = LocalView.current
    val index = dockPages.indexOf(page)
    val motion = remember { Motion(index.coerceAtLeast(0).toFloat()) }
    val go by rememberUpdatedState(navigate)
    val current by rememberUpdatedState(index)
    val settings = index == -1
    fun pulse() { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    fun choose(i: Int) {
        if (i != motion.tick) pulse()
        motion.tick = i
        motion.target = i
        motion.held = false
        motion.release++
        go(dockPages[i])
    }
    LaunchedEffect(index, motion.held, motion.release, reduced) {
        if (index >= 0 && !motion.held) motion.target = index
        motion.settle(reduced)
    }
    Row(modifier.widthIn(max = 490.dp).fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassShell(Modifier.weight(1f).height(64.dp), backdrop, { (motion.x + .5f) / 4f }) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(5.dp)) {
                val density = LocalDensity.current
                val w = constraints.maxWidth.toFloat()
                val extra = with(density) { min(78.dp.toPx(), (w - 192.dp.toPx()).coerceAtLeast(0f)) }
                val stride = (w - extra) / 4f
                val compact = extra < with(density) { 51.dp.toPx() } || density.fontScale > 1.22f
                val expand by animateFloatAsState(if (settings && !motion.held) 0f else 1f,
                    if (reduced) snap() else spring(.85f, 490f), label = "selection")
                val drag = Modifier.pointerInput(stride, reduced) {
                    detectHorizontalDragGestures(onDragStart = {
                        motion.held = true
                        motion.tracker.resetTracking()
                        motion.raw = motion.x
                        motion.tick = motion.x.roundToInt().coerceIn(0, 3)
                        motion.speed = 0f
                    }, onDragCancel = {
                        motion.target = current.coerceAtLeast(0)
                        motion.speed = 0f
                        motion.held = false
                        motion.release++
                    }, onDragEnd = {
                        choose(snapIndex(motion.x, if (reduced) 0f else motion.speed))
                    }) { change, delta ->
                        change.consume()
                        motion.tracker.addPosition(change.uptimeMillis, change.position)
                        motion.speed = (motion.tracker.calculateVelocity().x / stride).coerceIn(-16f, 16f)
                        motion.raw += delta / stride
                        motion.x = if (reduced) motion.raw.coerceIn(0f, 3f) else magneticPosition(motion.raw)
                        val tick = motion.x.roundToInt().coerceIn(0, 3)
                        if (motion.tick != tick) { pulse(); motion.tick = tick }
                    }
                }
                val active = motion.x.roundToInt().coerceIn(0, 3)
                val dark = isNight
                val tint = ink.primary
                Canvas(Modifier.fillMaxSize()) {
                    if (expand < .01f) return@Canvas
                    val v = if (reduced) 0f else tanh(motion.speed * .13f)
                    val travel = if (reduced) 0f else abs(motion.x - active).coerceAtMost(.5f)
                    val rx = (stride + extra) * .5f * (1f + .14f * abs(v) - .24f * travel)
                    val ry = size.height * (.475f - .052f * abs(v))
                    val x = (stride + extra) / 2 + motion.x * stride
                    val y = size.height / 2
                    val left = max(-3.dp.toPx(), x - rx + v * ry * .21f)
                    val right = min(size.width + 3.dp.toPx(), x + rx + v * ry * .21f)
                    val a = ry * (1f - .2f * v)
                    val b = ry * (1f + .2f * v)
                    val path = Path().apply {
                        moveTo(left, y)
                        cubicTo(left, y - ry * .58f, left + .4f*a, y - ry, left + a, y - ry)
                        lineTo(right - b, y - ry)
                        cubicTo(right - .4f*b, y - ry, right, y - .58f*ry, right, y)
                        cubicTo(right, y + .58f*ry, right - .4f*b, y + ry, right - b, y + ry)
                        lineTo(left + a, y + ry)
                        cubicTo(left + .4f*a, y + ry, left, y + .58f*ry, left, y)
                        close()
                    }
                    drawPath(path, if (dark) tint.copy(.16f) else Color.White.copy(.91f), alpha = expand)
                    drawPath(path, Brush.radialGradient(listOf(Color.White.copy(.34f), Color.Transparent),
                        Offset(x + v * rx, -ry), ry * 2.7f), alpha = expand)
                    drawPath(path, Color.White.copy(if (dark) .22f else .93f), alpha = expand, style = Stroke(.9.dp.toPx()))
                }
                Row(Modifier.fillMaxSize().testTag("dock").selectableGroup().then(drag)) {
                    dockPages.forEachIndexed { i, tab ->
                        val part = (1f - abs(motion.x - i)).coerceIn(0f, 1f) * expand
                        val width = stride + extra * (part + (1 - expand) / 4)
                        val label = tab.title()
                        val lit = i == active && (!settings || motion.held)
                        val color = if (lit) ink.primary else ink.onSurface.copy(.78f)
                        Row(Modifier.fillMaxHeight().weight(width).selectable(i == index, role = Role.Tab) { choose(i) }
                            .clearLabel(label, i == index) { choose(i) },
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            val reveal = ((part - .5f) * 2f).coerceIn(0f, 1f)
                            if (compact && lit) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Mark(tab.icon, color = color, size = 19)
                                    Text(label, style = type.labelSmall, maxLines = 1, color = color,
                                        overflow = TextOverflow.Ellipsis, modifier = Modifier.graphicsLayer { alpha = reveal })
                                }
                            } else {
                                Mark(tab.icon, color = color, size = 22)
                                if (lit) Text(label, style = type.labelLarge, color = color, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, modifier = Modifier.clipToBounds()
                                        .layout { measurable, constraints ->
                                            val text = measurable.measure(constraints.copy(maxWidth = 90.dp.roundToPx()))
                                            layout((text.width * reveal).roundToInt().coerceAtMost(constraints.maxWidth),
                                                text.height) { text.place(0, 0) }
                                        }.graphicsLayer { alpha = reveal }.padding(start = 5.dp))
                            }
                        }
                    }
                }
            }
        }
        GlassShell(Modifier.size(60.dp), backdrop, { .35f }) {
            val label = Page.Settings.title()
            Box(Modifier.fillMaxSize().selectable(settings, role = Role.Tab) { pulse(); go(Page.Settings) }
                .clearLabel(label, settings) { go(Page.Settings) }, contentAlignment = Alignment.Center) {
                Mark(Glyph.Settings, color = if (settings) ink.primary else ink.onSurface, size = 25)
            }
        }
    }
}

private fun Modifier.clearLabel(title: String, active: Boolean, click: () -> Unit) = clearAndSetSemantics {
    contentDescription = title
    selected = active
    role = Role.Tab
    onClick { click(); true }
}
