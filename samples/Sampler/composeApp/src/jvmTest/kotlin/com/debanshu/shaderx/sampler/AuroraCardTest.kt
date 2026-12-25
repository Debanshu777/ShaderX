package com.debanshu.shaderx.sampler

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.debanshu.shaderlab.shaderx.factory.ShaderFactory
import com.debanshu.shaderlab.shaderx.factory.create
import com.debanshu.shaderlab.shaderx.playback.ShaderPlayback
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.impl.use
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/** Render the actual sample with a fixed clock so a palette change can be inspected in isolation. */
class AuroraCardTest {
    @Test
    fun membershipCardKeepsItsLetteringAcrossPhasesAndPalettes() {
        val output = File("build/reports/aurora").apply { mkdirs() }
        ShaderFactory.create().use { factory ->
            val playback = ShaderPlayback(initiallyPlaying = false)
            val sunset = mutableStateOf(false)
            val scene = ImageComposeScene(1280, 692, density = Density(2f)) {
                MaterialTheme { AuroraCard(playback, sunset.value, factory) { fail(it.message) } }
            }
            try {
                fun capture(name: String): IntArray {
                    Snapshot.sendApplyNotifications()
                    repeat(3) { scene.render(0).close() }
                    return scene.render(0).use { image ->
                        image.encodeToData(EncodedImageFormat.PNG)!!.use {
                            File(output, "$name.png").writeBytes(it.bytes)
                        }
                        Bitmap.makeFromImage(image).use { bitmap ->
                            IntArray(bitmap.width * bitmap.height) { bitmap.getColor(it % bitmap.width, it / bitmap.width) }
                        }
                    }
                }

                val first = capture("polar-night")
                playback.seekTo(6.0)
                val later = capture("polar-night-6s")
                sunset.value = true
                val warm = capture("afterglow-6s")
                assertEquals(Color.TRANSPARENT, first.first(), "Rounded corners clip the sky")
                val lettering = first.indices.filter { first[it] == Color.WHITE }
                assertTrue(lettering.size > 500)
                assertTrue(lettering.all { later[it] == Color.WHITE && warm[it] == Color.WHITE })
                assertTrue(first.indices.count { first[it] != later[it] } > first.size / 8)
                assertTrue(later.indices.count { later[it] != warm[it] } > later.size / 2)
                assertEquals(6.0, playback.positionSeconds)
            } finally {
                scene.close()
            }
        }
    }
}
