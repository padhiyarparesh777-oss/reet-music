package com.reetmusic.player.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.reetmusic.player.ui.theme.LocalReetGlassPalette
import com.reetmusic.player.ui.theme.ReetColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val LIQUID_GLASS_AGSL = """
uniform float2 uSize;
uniform float uRadius;
uniform float4 uTint;
uniform float uLightMode;
uniform float uHighlighted;

float sdRoundBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + r;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 gradRoundBox(float2 p, float2 b, float r) {
    float2 s = float2(p.x >= 0.0 ? 1.0 : -1.0, p.y >= 0.0 ? 1.0 : -1.0);
    float2 q = abs(p) - b + r;
    if (q.x > 0.0 && q.y > 0.0) {
        return s * normalize(q + 0.0001);
    } else if (q.x > q.y) {
        return float2(s.x, 0.0);
    } else {
        return float2(0.0, s.y);
    }
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float rad = clamp(uRadius, 1.0, min(halfSize.x, halfSize.y));
    float2 p = fragCoord - halfSize;
    float d = sdRoundBox(p, halfSize, rad);
    if (d > 1.0) return half4(0.0);

    float aa = 1.0 - smoothstep(-1.0, 0.5, d);
    float2 n = gradRoundBox(p, halfSize, rad);

    float bevel = clamp(min(halfSize.x, halfSize.y) * 0.5, 14.0, 42.0);
    float edge = smoothstep(-bevel, 0.0, d);
    float edge2 = edge * edge;

    // Base glass translucency
    float baseAlpha = mix(0.11, 0.52, uLightMode);
    float bodyAlpha = clamp(baseAlpha + uTint.a * 0.55 + edge2 * 0.14, 0.08, 0.88);
    float3 baseCol = mix(float3(0.08, 0.11, 0.18), float3(0.98, 0.98, 1.0), uLightMode);
    float3 glass = mix(baseCol, uTint.rgb, clamp(uTint.a * 0.85, 0.0, 0.85));

    // Chromatic rim dispersion at outer bevel
    float rimZone = smoothstep(-5.5, -0.4, d);
    float3 caRim = float3(
        max(0.0, n.x * 0.5 + 0.5),
        0.75,
        max(0.0, -n.x * 0.5 + 0.5)
    );
    glass += caRim * rimZone * mix(0.12, 0.08, uLightMode);

    // Top-left specular highlight
    float2 lightDir = normalize(float2(-0.68, -0.73));
    float lDot = dot(n, lightDir);
    float rimLine = smoothstep(-3.2, -0.5, d) * smoothstep(0.5, -0.2, d);
    float spec = 0.25 + 0.75 * pow(max(lDot, 0.0), 1.4);
    float3 rimColor = mix(float3(0.86, 0.95, 1.0), float3(1.0, 1.0, 1.0), uLightMode);
    glass += rimColor * rimLine * spec * (0.65 + uHighlighted * 0.3);

    // Soft bottom-right inner shadow
    float innerShadow = smoothstep(-16.0, 0.0, d) * max(-lDot, 0.0);
    glass *= (1.0 - innerShadow * mix(0.28, 0.10, uLightMode));

    // Top optical sheen
    float sheen = smoothstep(0.35, -0.95, p.y / halfSize.y) * mix(0.10, 0.22, uLightMode);
    glass += float3(sheen);

    return half4(glass * aa, bodyAlpha * aa);
}
"""

private const val METABALL_AGSL = """
uniform float2 uSize;
uniform float4 uDrop0;
uniform float4 uDrop1;
uniform float4 uDrop2;
uniform float4 uAccent;
uniform float uLightMode;

float smin(float a, float b, float k) {
    float h = clamp(0.5 + 0.5 * (b - a) / k, 0.0, 1.0);
    return mix(b, a, h) - k * h * (1.0 - h);
}

float evalMeta(float2 p) {
    float d0 = length(p - uDrop0.xy) - uDrop0.z;
    float d1 = length(p - uDrop1.xy) - uDrop1.z;
    float d2 = length(p - uDrop2.xy) - uDrop2.z;
    return smin(smin(d0, d1, 28.0), d2, 28.0);
}

half4 main(float2 fragCoord) {
    float2 center = uSize * 0.5;
    float2 p = fragCoord - center;
    float d = evalMeta(p);
    if (d > 2.0) return half4(0.0);

    float aa = 1.0 - smoothstep(-1.0, 1.0, d);
    float eps = 1.5;
    float2 grad = normalize(float2(
        evalMeta(p + float2(eps, 0.0)) - evalMeta(p - float2(eps, 0.0)),
        evalMeta(p + float2(0.0, eps)) - evalMeta(p - float2(0.0, eps))
    ) + 0.0001);

    float edge = smoothstep(-22.0, 0.0, d);
    float dome = clamp(-d / 24.0, 0.0, 1.0);
    float3 n3 = normalize(float3(grad * (0.35 + 0.65 * edge), sqrt(max(0.06, 1.0 - edge * 0.85))));
    float3 light3 = normalize(float3(-0.55, -0.70, 0.45));
    float spec = pow(max(dot(reflect(-light3, n3), float3(0.0, 0.0, 1.0)), 0.0), 18.0);
    float fresnel = pow(1.0 - n3.z, 2.1);

    float3 base = mix(uAccent.rgb * 0.72, float3(0.88, 0.95, 1.0), dome * 0.75 + fresnel * 0.45);
    float3 col = base + float3(0.95, 0.98, 1.0) * spec * 0.9;
    float rim = smoothstep(-3.0, -0.3, d) * max(dot(grad, normalize(float2(-0.7, -0.7))), 0.0);
    col += float3(0.7, 0.92, 1.0) * rim * 0.75;

    float alpha = aa * mix(0.92, 0.88, uLightMode);
    return half4(col * alpha, alpha);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun rememberLiquidGlassShader(): RuntimeShader {
    return remember { RuntimeShader(LIQUID_GLASS_AGSL) }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    tintColor: Color? = null,
    tintAlpha: Float = 0.12f,
    highlighted: Boolean = false,
    elevation: Dp = 10.dp,
    contentAlignment: Alignment = Alignment.TopStart,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalReetGlassPalette.current
    val resolvedTint = tintColor ?: if (highlighted) palette.accent else Color.White
    val resolvedAlpha = if (highlighted) maxOf(tintAlpha, 0.18f) else tintAlpha
    val shape = RoundedCornerShape(cornerRadius)
    val density = LocalDensity.current
    val radiusPx = with(density) { cornerRadius.toPx() }

    val shaderModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = rememberLiquidGlassShader()
        Modifier.drawBehind {
            val r = minOf(radiusPx, minOf(size.width, size.height) * 0.5f)
            shader.setFloatUniform("uSize", size.width.coerceAtLeast(2f), size.height.coerceAtLeast(2f))
            shader.setFloatUniform("uRadius", r.coerceAtLeast(1f))
            shader.setFloatUniform("uTint", resolvedTint.red, resolvedTint.green, resolvedTint.blue, resolvedAlpha)
            shader.setFloatUniform("uLightMode", if (palette.isLight) 1f else 0f)
            shader.setFloatUniform("uHighlighted", if (highlighted) 1f else 0f)
            drawRoundRect(
                brush = ShaderBrush(shader),
                cornerRadius = CornerRadius(r, r)
            )
        }
    } else {
        val fillTop = if (palette.isLight) Color.White.copy(alpha = 0.74f) else resolvedTint.copy(alpha = resolvedAlpha + 0.05f)
        val fillBottom = if (palette.isLight) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.04f)
        val borderBrush = Brush.linearGradient(
            colors = listOf(
                if (highlighted) palette.accent.copy(alpha = 0.7f) else Color.White.copy(alpha = if (palette.isLight) 0.95f else 0.34f),
                Color.White.copy(alpha = 0.08f),
                if (highlighted) palette.accentSecondary.copy(alpha = 0.45f) else palette.accent.copy(alpha = 0.22f)
            )
        )
        Modifier
            .background(Brush.verticalGradient(listOf(fillTop, fillBottom)), shape)
            .border(BorderStroke(1.dp, borderBrush), shape)
    }

    val shadowColor = if (palette.isLight) Color(0x28000000) else Color(0x99000000)
    val finalMod = modifier
        .shadow(elevation = elevation, shape = shape, ambientColor = shadowColor, spotColor = shadowColor)
        .clip(shape)
        .then(shaderModifier)
        .let { m -> if (onClick != null) m.clickable(onClick = onClick) else m }

    Box(modifier = finalMod, contentAlignment = contentAlignment, content = content)
}

/**
 * 01: Jelly Button — squashes and wobbles like a water drop under spring physics when pressed.
 */
@Composable
fun JellyGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintColor: Color? = null,
    highlighted: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val scope = rememberCoroutineScope()
    val scaleX = remember { Animatable(1f) }
    val scaleY = remember { Animatable(1f) }

    Box(
        modifier = modifier
            .graphicsLayer {
                this.scaleX = scaleX.value
                this.scaleY = scaleY.value
            }
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        scope.launch {
                            scaleX.animateTo(1.16f, spring(dampingRatio = 0.55f, stiffness = 500f))
                        }
                        scope.launch {
                            scaleY.animateTo(0.84f, spring(dampingRatio = 0.55f, stiffness = 500f))
                        }
                        val released = tryAwaitRelease()
                        scope.launch {
                            scaleX.animateTo(
                                targetValue = 1f,
                                initialVelocity = -2.8f,
                                animationSpec = spring(dampingRatio = 0.32f, stiffness = 320f)
                            )
                        }
                        scope.launch {
                            scaleY.animateTo(
                                targetValue = 1f,
                                initialVelocity = 3.0f,
                                animationSpec = spring(dampingRatio = 0.32f, stiffness = 320f)
                            )
                        }
                        if (released) onClick()
                    }
                )
            }
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxSize(),
            cornerRadius = cornerRadius,
            tintColor = tintColor,
            tintAlpha = if (highlighted) 0.24f else 0.12f,
            highlighted = highlighted,
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * 02: Elastic Switch — glass knob stretches mid-flight while track illuminates green / blue.
 */
@Composable
fun ElasticGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = ReetColors.LiquidGreen
) {
    val palette = LocalReetGlassPalette.current
    val progress = remember { Animatable(if (checked) 1f else 0f) }

    LaunchedEffect(checked) {
        progress.animateTo(
            targetValue = if (checked) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = 340f)
        )
    }

    val trackTint by animateColorAsState(
        targetValue = if (checked) activeColor else if (palette.isLight) Color(0xFFB4B8C2) else Color(0xFF4B5565),
        animationSpec = tween(220),
        label = "switchTrackTint"
    )

    val p = progress.value
    val velocityStretch = (abs(progress.velocity) * 0.11f).coerceIn(0f, 0.38f)
    val knobScaleX = 1f + velocityStretch
    val knobScaleY = 1f / (1f + velocityStretch * 0.45f)

    Box(
        modifier = modifier
            .width(64.dp)
            .height(34.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
    ) {
        LiquidGlassSurface(
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 17.dp,
            tintColor = trackTint,
            tintAlpha = if (checked) 0.65f else 0.22f,
            highlighted = checked,
            elevation = 4.dp
        ) {}

        val knobXOffset = with(LocalDensity.current) { (p * 30.dp.toPx()).roundToInt() }
        LiquidGlassSurface(
            modifier = Modifier
                .offset { IntOffset(knobXOffset, 0) }
                .padding(3.dp)
                .size(width = 28.dp, height = 28.dp)
                .graphicsLayer {
                    scaleX = knobScaleX
                    scaleY = knobScaleY
                },
            cornerRadius = 14.dp,
            tintColor = Color.White,
            tintAlpha = if (palette.isLight) 0.75f else 0.48f,
            highlighted = true,
            elevation = 6.dp
        ) {}
    }
}

/**
 * 03: Magnifying Liquid Slider — liquid fills behind a glass bead thumb that magnifies scale values underneath.
 */
@Composable
fun MagnifyingLiquidSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    liquidColor: Color? = null,
    enabled: Boolean = true,
    scaleLabels: List<String> = emptyList()
) {
    val palette = LocalReetGlassPalette.current
    val fillCol = liquidColor ?: palette.accent
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val normalizedTarget = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember(normalizedTarget) { mutableFloatStateOf(normalizedTarget) }
    val activeFraction = if (isDragging) dragFraction else normalizedTarget

    val animatedBeadScale by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
        label = "beadScale"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(valueRange) {
                                detectTapGestures { offset ->
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    dragFraction = frac
                                    onValueChange(valueRange.start + frac * span)
                                    onValueChangeFinished?.invoke()
                                }
                            }
                            .pointerInput(valueRange) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        isDragging = true
                                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        dragFraction = frac
                                        onValueChange(valueRange.start + frac * span)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        dragFraction = frac
                                        onValueChange(valueRange.start + frac * span)
                                    },
                                    onDragEnd = {
                                        isDragging = false
                                        onValueChangeFinished?.invoke()
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                    }
                                )
                            }
                    } else Modifier
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            val trackWidthPx = constraints.maxWidth.toFloat()
            val beadWidthDp = 38.dp
            val beadWidthPx = with(LocalDensity.current) { beadWidthDp.toPx() }
            val usablePx = (trackWidthPx - beadWidthPx).coerceAtLeast(1f)
            val beadOffsetPx = (activeFraction * usablePx).roundToInt()

            // Track shell
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp),
                cornerRadius = 6.dp,
                tintColor = Color.White,
                tintAlpha = if (palette.isLight) 0.25f else 0.08f,
                elevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(activeFraction.coerceAtLeast(0.01f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    fillCol.copy(alpha = if (enabled) 0.85f else 0.3f),
                                    palette.accentGlow.copy(alpha = if (enabled) 0.95f else 0.35f)
                                )
                            )
                        )
                )
            }

            // Glass bead thumb
            LiquidGlassSurface(
                modifier = Modifier
                    .offset { IntOffset(beadOffsetPx, 0) }
                    .size(width = beadWidthDp, height = 28.dp)
                    .graphicsLayer {
                        scaleX = animatedBeadScale
                        scaleY = animatedBeadScale
                    },
                cornerRadius = 14.dp,
                tintColor = Color.White,
                tintAlpha = if (palette.isLight) 0.70f else 0.30f,
                highlighted = isDragging,
                elevation = 8.dp
            ) {}
        }

        if (scaleLabels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                scaleLabels.forEachIndexed { idx, label ->
                    val labelPos = if (scaleLabels.size > 1) idx.toFloat() / (scaleLabels.size - 1) else 0f
                    val dist = abs(activeFraction - labelPos)
                    val magnify = (1f - (dist * 4f).coerceIn(0f, 1f))
                    val textScale = 1f + magnify * 0.28f
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (magnify > 0.35f) fillCol else palette.textMuted,
                        fontWeight = if (magnify > 0.35f) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.graphicsLayer {
                            scaleX = textScale
                            scaleY = textScale
                        }
                    )
                }
            }
        }
    }
}

/**
 * 10: Three Mercury Metaball Drops Loader — AGSL smooth-min shader on API 33+ with Canvas fallback on API 26-32.
 */
@Composable
fun MetaballLiquidLoader(
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    onTap: (() -> Unit)? = null
) {
    val palette = LocalReetGlassPalette.current
    var timeSec by remember { mutableFloatStateOf(0f) }
    var impulse by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isActive) {
        var last = System.nanoTime()
        while (true) {
            val now = System.nanoTime()
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            last = now
            if (isActive) {
                timeSec += dt
            }
            impulse = (impulse - dt * 1.8f).coerceAtLeast(0f)
            delay(16L)
        }
    }

    val spread = 1f + impulse * 0.85f
    val d0x = sin(timeSec * 1.8f) * 52f * spread
    val d0y = cos(timeSec * 2.2f) * 10f * spread
    val d1x = sin(timeSec * 1.8f + 2.1f) * 48f * spread
    val d1y = sin(timeSec * 2.0f) * 14f * spread
    val d2x = cos(timeSec * 1.4f) * 38f * spread
    val d2y = cos(timeSec * 2.4f + 1.0f) * 10f * spread

    val clickMod = Modifier.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null
    ) {
        impulse = 1f
        onTap?.invoke()
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(METABALL_AGSL) }
        Canvas(modifier = modifier.then(clickMod)) {
            shader.setFloatUniform("uSize", size.width.coerceAtLeast(2f), size.height.coerceAtLeast(2f))
            shader.setFloatUniform("uDrop0", d0x, d0y, 24f, 0f)
            shader.setFloatUniform("uDrop1", d1x, d1y, 20f, 0f)
            shader.setFloatUniform("uDrop2", d2x, d2y, 17f, 0f)
            shader.setFloatUniform("uAccent", palette.accent.red, palette.accent.green, palette.accent.blue, 1f)
            shader.setFloatUniform("uLightMode", if (palette.isLight) 1f else 0f)
            drawRect(brush = ShaderBrush(shader))
        }
    } else {
        Canvas(modifier = modifier.then(clickMod)) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            listOf(
                Triple(Offset(c.x + d0x, c.y + d0y), 24f, palette.accent),
                Triple(Offset(c.x + d1x, c.y + d1y), 20f, palette.accentSecondary),
                Triple(Offset(c.x + d2x, c.y + d2y), 17f, Color.White)
            ).forEach { (pos, rad, col) ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, col, col.copy(alpha = 0.4f)),
                        center = pos - Offset(rad * 0.3f, rad * 0.3f),
                        radius = rad * 1.4f
                    ),
                    radius = rad,
                    center = pos
                )
            }
        }
    }
}

/**
 * 10b: Liquid-filling Progress Pill with surface wave.
 */
@Composable
fun LiquidFillPill(
    progress: Float,
    label: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalReetGlassPalette.current
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            phase += 0.14f
            delay(16L)
        }
    }
    val clamped = progress.coerceIn(0f, 1f)

    LiquidGlassSurface(
        modifier = modifier.height(46.dp),
        cornerRadius = 23.dp,
        highlighted = true,
        elevation = 6.dp
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillW = size.width * clamped
            if (fillW > 2f) {
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(fillW, 0f)
                    val steps = 12
                    for (i in 0..steps) {
                        val y = size.height * (i.toFloat() / steps)
                        val wave = sin(y * 0.14f + phase) * (if (clamped in 0.04f..0.96f) 4.5f else 0f)
                        lineTo((fillW + wave).coerceIn(0f, size.width), y)
                    }
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.horizontalGradient(
                        listOf(
                            palette.accentSecondary.copy(alpha = 0.72f),
                            palette.accent.copy(alpha = 0.88f)
                        )
                    )
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (clamped > 0.45f) ReetColors.DeepNavy else palette.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * 07: Dropping Glass Notifications (stack up to 3, spring drop-in, auto-dismiss).
 */
data class GlassNotification(
    val id: Long = System.nanoTime(),
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
fun DroppingGlassNotificationHost(
    notifications: List<GlassNotification>,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        notifications.take(3).forEachIndexed { index, item ->
            val enterOffset = remember(item.id) { Animatable(-80f) }
            val targetScale = 1f - index * 0.03f
            val animScale by animateFloatAsState(
                targetValue = targetScale,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
                label = "notifScale"
            )
            LaunchedEffect(item.id) {
                enterOffset.animateTo(0f, spring(dampingRatio = 0.58f, stiffness = 280f))
            }

            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = enterOffset.value
                        scaleX = animScale
                        scaleY = animScale
                    },
                cornerRadius = 20.dp,
                tintColor = item.tint,
                tintAlpha = 0.20f,
                highlighted = index == 0,
                elevation = 14.dp,
                onClick = { onDismiss(item.id) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(item.tint.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.tint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = LocalReetGlassPalette.current.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalReetGlassPalette.current.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * 04: Sliding & Draggable Liquid Glass Bottom Tab Bar.
 */
data class GlassTabItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector
)

@Composable
fun <T> SlidingGlassBottomBar(
    items: List<GlassTabItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalReetGlassPalette.current
    val selectedIdx = items.indexOfFirst { it.value == selected }.coerceAtLeast(0)
    val lensIdx = remember { Animatable(selectedIdx.toFloat()) }
    val scope = rememberCoroutineScope()
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(selectedIdx) {
        if (!isDragging) {
            lensIdx.animateTo(
                targetValue = selectedIdx.toFloat(),
                animationSpec = spring(dampingRatio = 0.66f, stiffness = 310f)
            )
        }
    }

    val velocityStretch = (abs(lensIdx.velocity) * 0.045f).coerceIn(0f, 0.22f)

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(66.dp),
        cornerRadius = 28.dp,
        tintColor = Color.White,
        tintAlpha = if (palette.isLight) 0.55f else 0.10f,
        elevation = 16.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .pointerInput(items) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            val tabW = size.width.toFloat() / items.size.coerceAtLeast(1)
                            val target = (offset.x / tabW - 0.5f).coerceIn(0f, (items.size - 1).toFloat())
                            scope.launch { lensIdx.snapTo(target) }
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val tabW = size.width.toFloat() / items.size.coerceAtLeast(1)
                            val target = (change.position.x / tabW - 0.5f).coerceIn(0f, (items.size - 1).toFloat())
                            scope.launch { lensIdx.snapTo(target) }
                        },
                        onDragEnd = {
                            isDragging = false
                            val snapped = lensIdx.value.roundToInt().coerceIn(0, items.lastIndex)
                            onSelect(items[snapped].value)
                            scope.launch {
                                lensIdx.animateTo(
                                    snapped.toFloat(),
                                    spring(dampingRatio = 0.66f, stiffness = 320f)
                                )
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            val snapped = lensIdx.value.roundToInt().coerceIn(0, items.lastIndex)
                            scope.launch {
                                lensIdx.animateTo(snapped.toFloat(), spring(dampingRatio = 0.66f, stiffness = 320f))
                            }
                        }
                    )
                }
        ) {
            val tabWidthDp = maxWidth / items.size.coerceAtLeast(1)
            val lensX = with(LocalDensity.current) { (lensIdx.value * tabWidthDp.toPx()).roundToInt() }

            // Sliding Glass Lens Pill
            LiquidGlassSurface(
                modifier = Modifier
                    .offset { IntOffset(lensX, 0) }
                    .width(tabWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = 1f + velocityStretch
                        scaleY = 1f - velocityStretch * 0.25f
                    },
                cornerRadius = 22.dp,
                tintColor = palette.accent,
                tintAlpha = if (palette.isLight) 0.26f else 0.22f,
                highlighted = true,
                elevation = 4.dp
            ) {}

            // Tab icons & labels
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val isSelected = idx == selectedIdx
                    val contentColor = if (isSelected) palette.accent else palette.textMuted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(item.value) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = contentColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
