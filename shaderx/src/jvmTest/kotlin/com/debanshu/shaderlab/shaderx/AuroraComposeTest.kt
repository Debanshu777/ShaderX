package com.debanshu.shaderlab.shaderx

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.debanshu.shaderlab.shaderx.compose.LocalShaderFactory
import com.debanshu.shaderlab.shaderx.compose.auroraBackground
import com.debanshu.shaderlab.shaderx.compose.rememberShaderPlayback
import com.debanshu.shaderlab.shaderx.factory.ShaderFactory
import com.debanshu.shaderlab.shaderx.factory.create
import com.debanshu.shaderlab.shaderx.playback.ShaderPlayback
import com.debanshu.shaderlab.shaderx.result.ShaderError
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.impl.use
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class AuroraComposeTest {
    @Test
    fun noArgumentBackgroundAnimatesAnEmptyBoxAndStopsOnRemoval() {
        ShaderFactory.create().use { factory ->
            val visible = mutableStateOf(true)
            val width = mutableStateOf(64.dp)
            val scene = ImageComposeScene(64, 32) {
                CompositionLocalProvider(LocalShaderFactory provides factory) {
                    if (visible.value) Box(Modifier.size(width.value, 32.dp).auroraBackground())
                }
            }
            try {
                val start = scene.pixels(1)
                assertTrue(start.all { it ushr 24 == 255 })
                assertTrue(start.toSet().size > 32, "Expected shaded regions across the card")
                assertTrue(scene.hasInvalidations())
                val later = scene.pixels(6)
                assertTrue(start.indices.count { start[it] != later[it] } > start.size / 8)
                width.value = 0.dp
                assertTrue(scene.pixels(7).all { it == 0 })
                assertFalse(scene.hasInvalidations(), "An empty target must not keep its clock running")
                width.value = 64.dp
                assertTrue(scene.pixels(8).all { it ushr 24 == 255 })
                assertTrue(scene.hasInvalidations())
                visible.value = false
                assertTrue(scene.pixels(9).all { it == 0 })
                assertFalse(scene.hasInvalidations(), "Removing Aurora must stop its clock")
                assertEquals(1, factory.cacheSize, "The caller still owns the compiled source")
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun reducedMotionAllowsSeekingAndResizingWithoutAnImplicitSecondClock() {
        ShaderFactory.create().use { factory ->
            val width = mutableStateOf(64.dp)
            val glow = mutableStateOf(Color.Cyan)
            lateinit var clock: ShaderPlayback
            val scene = ImageComposeScene(64, 32) {
                clock = rememberShaderPlayback(initialPositionSeconds = 3.0, reducedMotion = true)
                Box(Modifier.size(width.value, 32.dp).auroraBackground(
                    glowColor = glow.value, playback = clock, factory = factory,
                ))
            }
            try {
                val start = scene.pixels(1)
                assertContentEquals(start, scene.pixels(6))
                assertFalse(scene.hasInvalidations())
                clock.seekTo(9.0)
                val sought = scene.pixels(7)
                assertFalse(start.contentEquals(sought))
                glow.value = Color.Red
                val edited = scene.pixels(8)
                assertFalse(sought.contentEquals(edited))
                width.value = 32.dp
                val resized = scene.pixels(9)
                assertTrue(resized.indices.filter { it % 64 >= 32 }.all { resized[it] == 0 })
                assertTrue(resized.indices.any { it % 64 < 32 && resized[it] != edited[it] })
                assertEquals(9.0, clock.positionSeconds)
                width.value = 64.dp
                glow.value = Color.Cyan
                assertContentEquals(sought, scene.pixels(10))
                assertFalse(scene.hasInvalidations())
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun unsupportedFactoryUsesStaticGradientOrCustomBrushAndRecoversBehindSharpContent() {
        ShaderFactory.create().use { factory ->
            val unsupported = object : ShaderFactory by factory {}
            val renderer = mutableStateOf<ShaderFactory>(unsupported)
            val fallback = mutableStateOf<Brush?>(null)
            val errors = mutableListOf<ShaderError>()
            val scene = ImageComposeScene(64, 32) {
                Box(Modifier.size(64.dp, 32.dp).auroraBackground(
                    factory = renderer.value, fallback = fallback.value, onError = { errors += it },
                )) {
                    Box(Modifier.size(8.dp).background(Color.Green))
                }
            }
            try {
                val gradient = scene.pixels(1)
                assertIs<ShaderError.UnsupportedEffect>(errors.single())
                assertEquals(0, factory.cacheSize)
                assertTrue(gradient.toSet().size > 16, "The default fallback should fill the card with a gradient")
                assertFalse(scene.hasInvalidations(), "A fallback needs no animation frames")
                fallback.value = SolidColor(Color.Magenta)
                val custom = scene.pixels(2)
                renderer.value = factory
                val live = scene.pixels(3)
                assertTrue(scene.hasInvalidations())
                for (i in custom.indices) {
                    val foreground = i % 64 < 8 && i / 64 < 8
                    assertEquals(if (foreground) Color.Green.toArgb() else Color.Magenta.toArgb(), custom[i])
                    if (foreground) assertEquals(Color.Green.toArgb(), live[i])
                }
                assertFalse(custom.contentEquals(live))
                renderer.value = unsupported
                assertContentEquals(custom, scene.pixels(4))
                assertFalse(scene.hasInvalidations())
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun unsupportedRendererIgnoresSharedClockTicksAndRejoinsAtCurrentPhase() {
        ShaderFactory.create().use { factory ->
            val renderer = mutableStateOf<ShaderFactory>(object : ShaderFactory by factory {})
            val clock = ShaderPlayback(initiallyPlaying = false)
            var errors = 0
            val scene = ImageComposeScene(64, 32) {
                Box(Modifier.size(64.dp, 32.dp).auroraBackground(
                    playback = clock, factory = renderer.value, onError = { errors++ },
                ))
            }
            try {
                val gradient = scene.pixels(1)
                clock.seekTo(7.0)
                assertContentEquals(gradient, scene.pixels(2))
                assertEquals(1, errors)
                renderer.value = factory
                val recovered = scene.pixels(3)
                assertFalse(gradient.contentEquals(recovered))
                clock.seekTo(0.0)
                assertFalse(recovered.contentEquals(scene.pixels(4)))
                clock.seekTo(7.0)
                assertContentEquals(recovered, scene.pixels(5))
                assertFalse(scene.hasInvalidations())
            } finally {
                scene.close()
            }
        }
    }

    private fun ImageComposeScene.pixels(seconds: Long): IntArray {
        Snapshot.sendApplyNotifications()
        val time = seconds * 1_000_000_000L
        // Drain sizing, snapshot creation and draw at the same phase.
        repeat(3) { render(time).close() }
        return render(time).use { image ->
            Bitmap.makeFromImage(image).use { bitmap ->
                IntArray(bitmap.width * bitmap.height) { bitmap.getColor(it % bitmap.width, it / bitmap.width) }
            }
        }
    }
}
