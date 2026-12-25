package com.debanshu.shaderlab.shaderx.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import com.debanshu.shaderlab.shaderx.authoring.ShaderBackground
import com.debanshu.shaderlab.shaderx.authoring.ShaderBinding
import com.debanshu.shaderlab.shaderx.authoring.ShaderDefinition
import com.debanshu.shaderlab.shaderx.authoring.ShaderProgram
import com.debanshu.shaderlab.shaderx.authoring.proceduralBackground
import com.debanshu.shaderlab.shaderx.factory.ShaderFactory
import com.debanshu.shaderlab.shaderx.factory.backgroundRouteError
import com.debanshu.shaderlab.shaderx.parameter.ColorParameterDefinition
import com.debanshu.shaderlab.shaderx.parameter.ParameterSchema
import com.debanshu.shaderlab.shaderx.parameter.ParameterValues
import com.debanshu.shaderlab.shaderx.playback.ShaderPlayback
import com.debanshu.shaderlab.shaderx.result.ShaderError

/**
 * Draws moving curtains of light behind sharp foreground content. Give the element a size and
 * place any shape clip before this modifier, e.g. `Modifier.fillMaxSize().auroraBackground()`.
 *
 * [baseColor] sets the night sky, [glowColor] the luminous edge and [accentColor] the second
 * curtain. Supply specified Compose colors. The shader uses 8-bit sRGB colors, including alpha.
 * Color and size changes retain the current phase.
 *
 * By default a composition-scoped clock runs while this background renders successfully.
 * To pause, seek, change speed or respect host visibility and reduced motion, pass [playback]
 * from [rememberShaderPlayback]. Aurora only reads a supplied clock and never drives or closes it.
 *
 * Until ready or if rendering fails (including Android API 31–32), [fallback] paints the whole
 * background. Null selects a static gradient from the palette. [onError] reports rendering
 * failures. Snapshot ownership and [factory] lifetime follow [shaderBackground].
 */
@Composable
public fun Modifier.auroraBackground(
    baseColor: Color = Color(AuroraBackground.base.defaultValue),
    glowColor: Color = Color(AuroraBackground.glow.defaultValue),
    accentColor: Color = Color(AuroraBackground.accent.defaultValue),
    playback: ShaderPlayback? = null,
    fallback: Brush? = null,
    factory: ShaderFactory = LocalShaderFactory.current,
    onError: ((ShaderError) -> Unit)? = null,
): Modifier {
    val values = remember(baseColor, glowColor, accentColor) {
        AuroraBackground.values(baseColor, glowColor, accentColor)
    }
    val brush = fallback ?: remember(baseColor, glowColor, accentColor) {
        Brush.linearGradient(
            0f to baseColor,
            0.45f to lerp(baseColor, accentColor, 0.58f),
            0.68f to lerp(baseColor, glowColor, 0.55f),
            1f to baseColor,
        )
    }
    // Wait for a snapshot before starting our clock. An unsupported route must settle on the brush.
    var ready by remember { mutableStateOf(false) }
    val clock = when {
        playback == null -> rememberShaderPlayback(active = ready)
        // A shared clock may keep advancing for other effects. Do not retry an absent renderer
        // at its frame rate. A factory replacement will resubscribe at the current position.
        backgroundRouteError(factory) != null -> remember { ShaderPlayback(initiallyPlaying = false) }
        else -> playback
    }
    val target = if (playback == null) onSizeChanged {
        if (it.width == 0 || it.height == 0) ready = false
    } else this
    return target.shaderBackground(
        background = AuroraBackground.declaration,
        values = values,
        playback = clock,
        fallback = brush,
        factory = factory,
        onReady = { ready = true },
        onError = { ready = false; onError?.invoke(it) },
    )
}

/** One immutable declaration. Each modifier supplies only its palette and playback position. */
internal object AuroraBackground {
    private const val ID = "aurora"
    val base = ColorParameterDefinition(ID, "baseColor", 0xFF080D26)
    val glow = ColorParameterDefinition(ID, "glowColor", 0xFF51F6CF)
    val accent = ColorParameterDefinition(ID, "accentColor", 0xFF9270FF)
    private val schema = ParameterSchema(ID, listOf(base, glow, accent))

    private fun Color.argb(): Long {
        require(isSpecified) { "Aurora requires specified colors" }
        return toArgb().toLong() and 0xFFFFFFFFL
    }

    fun values(baseColor: Color, glowColor: Color, accentColor: Color): ParameterValues =
        schema.defaults()
            .withValue(base.key, baseColor.argb())
            .withValue(glow.key, glowColor.argb())
            .withValue(accent.key, accentColor.argb())

    val declaration: ShaderBackground = ShaderDefinition(
        id = ID,
        displayName = "Aurora",
        schema = schema,
        program = ShaderProgram(
            bindings = listOf(
                ShaderBinding.resolution(),
                ShaderBinding.time(),
                ShaderBinding.color("sky", base.key),
                ShaderBinding.color("light", glow.key),
                ShaderBinding.color("veil", accent.key),
            ),
            source = """
                uniform float2 resolution;
                uniform float time;
                layout(color) uniform half4 sky;
                layout(color) uniform half4 light;
                layout(color) uniform half4 veil;

                // A narrow luminous hem, a diffuse halo below and longer rays above.
                float curtain(float d, float rays) {
                    float rise = max(d, 0.0);
                    float fall = max(-d, 0.0);
                    float haze = exp2(-rise * 5.5 - fall * 14.0);
                    float core = exp2(-rise * 19.0 - fall * 85.0);
                    return (0.54 * haze + 0.46 * core) * rays;
                }

                // A stationary, sparse star field. Size dots in physical pixels so they stay
                // round on both wide cards and portrait screens.
                float stars(float2 p) {
                    float cell = max(16.0, min(resolution.x, resolution.y) / 14.0);
                    float2 tile = p / cell;
                    float3 seed = fract(floor(tile).xyx * float3(0.1031, 0.1030, 0.0973));
                    seed += dot(seed, seed.yzx + 33.33);
                    float3 r = fract((seed.xxy + seed.yzz) * seed.zyx);
                    float2 offset = (fract(tile) - 0.1 - 0.8 * r.xy) * cell;
                    float radius = max(0.8, cell * 0.035);
                    return smoothstep(0.62, 1.0, r.z) * (1.0 - smoothstep(0.0, radius, length(offset)));
                }

                half4 premulColor(half4 c) { return half4(c.rgb * c.a, c.a); }

                half4 main(float2 p) {
                    float2 uv = p / resolution;
                    float t = time * 0.23;
                    // Lean rays toward a common vanishing point. Preserve the sweeping
                    // silhouette in normalized bounds, with finer folds on wide cards.
                    float x = uv.x + (uv.y - 0.5) * (0.28 - 0.20 * uv.x);
                    float u = x * clamp(resolution.x / resolution.y, 0.8, 2.2);
                    float fold = 5.4 * x + 0.62 * sin(8.0 * x - t) + 0.53 * sin(t * 0.7);
                    float y = 0.74 - 0.40 * x + 0.14 * sin(fold + t * 0.52)
                              + 0.050 * sin(fold * 3.0 - t)
                              + 0.012 * sin(31.0 * x + 1.1 * sin(t));
                    float strand = u + 0.034 * sin(12.0 * u - t) + 0.013 * sin(21.0 * u + t);
                    float rays = 0.83 + 0.105 * sin(58.0 * strand + t)
                               + 0.045 * sin(153.0 * strand - t) + 0.02 * sin(327.0 * strand);
                    float rear = 0.57 - 0.18 * x + 0.14 * sin(6.7 * x - t * 0.79 + 1.3)
                                 + 0.045 * sin(13.0 * x + t);
                    float violet = curtain(rear - uv.y, 0.9 + 0.1 * sin(49.0 * strand - t));
                    float mint = curtain(y - uv.y, rays);
                    float sweep = smoothstep(-0.1, 0.85, x);
                    float strength = 0.36 + 0.64 * sweep;
                    float wash = 0.02 + 0.12 * sweep * (1.0 - uv.y);
                    half4 color = mix(premulColor(sky), premulColor(veil),
                                      wash + 0.82 * strength * violet);
                    half4 edge = mix(premulColor(veil), premulColor(light),
                                     0.72 + 0.27 * sin(fold * 0.8 - 1.2 + 0.4 * sin(t)));
                    color = mix(color, edge, mint * (0.56 + 0.44 * sweep));
                    float sparkle = stars(p) * (1.0 - smoothstep(0.05, 0.75, uv.y));
                    return mix(color, premulColor(light), sparkle * 0.65);
                }
            """.trimIndent(),
        ),
    ).proceduralBackground()
}
