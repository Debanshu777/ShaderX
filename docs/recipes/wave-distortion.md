---
title: Animated wave distortion in Jetpack Compose
description: Animate a banner with ShaderX WaveEffect in Jetpack Compose or Compose Multiplatform. Tune the distortion, respect reduced motion, and handle Android fallback.
---

# Add wave distortion to a Compose banner

Use `WaveEffect` to bend a landscape as if you were looking through moving water.
Watch the river and the outline of the sun in this preview. Both shift while the
edges of the banner stay in place.

![A river, mountain ridges and a setting sun moving in a wave pattern](../assets/showcase/wave.gif){ .shaderx-demo width=480 height=300 }

## Animate just the artwork

[Install ShaderX 0.2.0](../getting-started.md), then pass a `Painter` from your
app to this decorative banner. The example uses the [preview settings](../effects.md#readme-gallery-recipes)
and works in Android app code or `commonMain`.

```kotlin
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import com.debanshu.shaderlab.shaderx.compose.LocalShaderFactory
import com.debanshu.shaderlab.shaderx.compose.controlledShaderEffect
import com.debanshu.shaderlab.shaderx.compose.rememberShaderPlayback
import com.debanshu.shaderlab.shaderx.effect.impl.WaveEffect
import com.debanshu.shaderlab.shaderx.factory.ShaderOperation
import com.debanshu.shaderlab.shaderx.factory.ShaderSupportStatus
import com.debanshu.shaderlab.shaderx.factory.querySupport

@Composable
fun WaveBanner(
    artwork: Painter,
    active: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val wave = remember { WaveEffect(amplitude = 16f, frequency = 9f) }
    val factory = LocalShaderFactory.current
    val support = remember(factory, wave) {
        factory.querySupport(ShaderOperation.ANIMATED_SESSION, wave)
    }
    val frame = modifier.fillMaxWidth().aspectRatio(8f / 5f).clipToBounds()
    val layer = if (support.status == ShaderSupportStatus.UNSUPPORTED) {
        frame
    } else {
        val playback = rememberShaderPlayback(
            active = active,
            reducedMotion = reducedMotion,
        )
        frame.controlledShaderEffect(wave, playback)
    }

    Image(
        painter = artwork,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = layer,
    )
}
```

Put the banner and any overlaid headline in the same `Box`, with the headline
drawn second. Applying the modifier to the whole `Box` would bend the letters too.
The outer clip keeps the filtered image inside its frame.

## Tune the shape and motion

- **Displacement.** `amplitude` ranges from `0f` to `50f` physical pixels per axis
  and defaults to `10f`. Try `4f` for a small thumbnail. If the borders look
  stretched, reduce this value. The shader clamps samples at the image edges.
- **Spacing.** `frequency` ranges from `1f` to `20f` and defaults to `5f`.
  Raise it to fit more bends across the same image.
- **Speed.** Add `initialSpeed = 0.5` to `rememberShaderPlayback` for half speed.
  The [playback clock](../compose.md#controlled-playback-in-development) owns
  time here, so leave `WaveEffect`'s `animate` and `time` at their defaults.

Pass `active = false` while the banner is off screen and set `reducedMotion`
from the user's motion preference. Either condition holds the current distortion
still. Playback resumes from that position if the banner stays in composition.

## Android fallback

Wave needs Android API 33 or newer. On API 31–32 the built-in factory reports
the [animation session as unsupported](../platforms.md#operation-queries-in-development),
so the banner shows the original artwork without starting a clock. A supported
route can still fail during rendering. Use the modifier's `onError` callback to
report those failures.
