package dev.builderapp

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp

val LocalGlass = staticCompositionLocalOf { "Auto" }
val LocalStill = staticCompositionLocalOf { false }
val isNight @Composable get() = ink.background.luminance() < .45f
val frost @Composable get() = if (isNight) Color(0xffd6efff) else Color.White

@Composable fun Modifier.atmosphere(): Modifier {
    val dark = isNight
    val base = if (dark) Color(0xff0b1119) else Color(0xffe9f1f5)
    val teal = if (dark) Color(0xff15443f) else Color(0xffbcebe1)
    val violet = if (dark) Color(0xff252944) else Color(0xffd7dcf6)
    return background(base).drawWithCache {
        val top = Brush.radialGradient(listOf(teal, Color.Transparent), Offset(size.width, 0f), size.minDimension * .96f)
        val bottom = Brush.radialGradient(listOf(violet, Color.Transparent), Offset(0f, size.height), size.minDimension * 1.25f)
        onDrawBehind { drawRect(top); drawRect(bottom) }
    }
}

@Composable fun edge() = BorderStroke(.8.dp, Brush.linearGradient(
    listOf(frost.copy(alpha = if (isNight) .24f else .98f), frost.copy(alpha = .045f), frost.copy(alpha = .16f))
))

@Composable fun Pane(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val tint = if (isNight) Color(0xff283340) else Color.White
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), border = edge(),
        color = tint.copy(alpha = if (LocalGlass.current == "Solid") 1f else if (isNight) .52f else .68f),
        contentColor = ink.onSurface) {
        Column(Modifier.padding(vertical = 4.dp), content = content)
    }
}

// The only layer recorded is the screen behind the dock. Icons and labels are
// drawn as siblings above the filtered crop, never through the shader.
class Backdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
    fun record(modifier: Modifier) = modifier.onGloballyPositioned { origin = it.positionInRoot() }
        .drawWithContent {
            if (!drawContext.canvas.nativeCanvas.isHardwareAccelerated) { drawContent(); return@drawWithContent }
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        }
}

@RequiresApi(33)
internal class Lens {
    private val shader = RuntimeShader("""
        uniform shader image;
        uniform float2 extent;
        uniform float focus;
        half4 main(float2 p) {
            float r = extent.y * 0.5;
            float2 center = float2(clamp(p.x, r, max(r, extent.x-r)), r);
            float2 d = (p-center)/r;
            float rim = smoothstep(0.53, 1.0, length(d));
            float2 lens = (p-float2(focus*extent.x,r))/r;
            float2 q = p - r*(0.13*rim*d + 0.09*lens*exp(-dot(lens,lens)));
            return image.eval(clamp(q,float2(0.0),extent));
        }
    """)
    fun effect(width: Float, height: Float, focus: Float): androidx.compose.ui.graphics.RenderEffect {
        shader.setFloatUniform("extent", width, height)
        shader.setFloatUniform("focus", focus)
        return RenderEffect.createChainEffect(RenderEffect.createRuntimeShaderEffect(shader, "image"),
            RenderEffect.createBlurEffect(height * .12f, height * .12f, Shader.TileMode.CLAMP)).asComposeRenderEffect()
    }
}

@Composable fun GlassShell(modifier: Modifier, backdrop: Backdrop?, focus: () -> Float,
                           content: @Composable BoxScope.() -> Unit) {
    val solid = LocalGlass.current == "Solid"
    val dark = isNight
    val tint = if (dark) Color(0xff232e3b) else Color.White
    val light = frost
    val lens = if (Build.VERSION.SDK_INT >= 33 && backdrop != null && LocalGlass.current != "Lite")
        remember { runCatching { Lens() }.getOrNull() } else null
    Box(modifier.shadow(if (solid) 0.dp else 12.dp, CircleShape).clip(CircleShape).border(edge(), CircleShape)) {
        if (backdrop != null && Build.VERSION.SDK_INT >= 31 && !solid) {
            var position by remember { mutableStateOf(Offset.Zero) }
            Box(Modifier.matchParentSize().onGloballyPositioned { position = it.positionInRoot() }
                .graphicsLayer {
                    clip = true
                    if (size.minDimension > 0) {
                        renderEffect = if (Build.VERSION.SDK_INT >= 33 && lens != null)
                            lens.effect(size.width, size.height, focus())
                        else BlurEffect(12.dp.toPx(), 12.dp.toPx(), TileMode.Clamp)
                    }
                }.drawBehind {
                    if (!drawContext.canvas.nativeCanvas.isHardwareAccelerated) return@drawBehind
                    val offset = backdrop.origin - position
                    translate(offset.x, offset.y) { drawLayer(backdrop.layer) }
                })
        }
        Canvas(Modifier.matchParentSize()) {
            drawRect(tint.copy(alpha = when {
                solid -> 1f
                backdrop == null || !drawContext.canvas.nativeCanvas.isHardwareAccelerated -> .97f
                dark -> .78f
                else -> .83f
            }))
            if (!solid) drawRect(Brush.radialGradient(listOf(light.copy(alpha = .21f), Color.Transparent),
                Offset(focus() * size.width, -size.height * .38f), size.height * 1.28f))
        }
        content()
    }
}

@Composable fun canSample(): Boolean = Build.VERSION.SDK_INT >= 31 && LocalView.current.isHardwareAccelerated &&
    LocalGlass.current != "Solid" && (LocalGlass.current != "Auto" ||
    !LocalView.current.context.getSystemService(android.app.ActivityManager::class.java).isLowRamDevice)

@Composable fun GlassDialog(onDismissRequest: () -> Unit, title: @Composable () -> Unit,
                            text: @Composable () -> Unit, confirmButton: @Composable () -> Unit,
                            dismissButton: (@Composable () -> Unit)? = null) {
    androidx.compose.ui.window.Dialog(onDismissRequest) {
        Surface(shape = RoundedCornerShape(28.dp), color = ink.surfaceContainer.copy(
            if (LocalGlass.current == "Solid") 1f else .98f), contentColor = ink.onSurface, border = edge()) {
            Column(Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                ProvideTextStyle(type.titleMedium, title)
                ProvideTextStyle(type.bodyMedium, text)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

// A folded stack of transparent planes, derived from the launcher mark.
@Composable fun StackMark(modifier: Modifier) {
    val light = if (isNight) Color(0xff8affdb) else Color(0xff00654b)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        for (i in 2 downTo 0) {
            val y = h * (.29f + i * .19f)
            val plane = Path().apply {
                moveTo(w*.05f, y)
                lineTo(w*.5f, y-h*.24f)
                lineTo(w*.95f, y)
                lineTo(w*.5f, y+h*.24f)
                close()
            }
            drawPath(plane, Brush.linearGradient(listOf(light.copy(.6f), light.copy(.09f)),
                start = Offset(0f, y-h*.24f), end = Offset(w, y+h*.24f)))
            drawPath(plane, light.copy(.88f - i*.19f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
    }
}
