---
title: Halftone image filter in Jetpack Compose
description: Create a halftone poster with ShaderX and Compose. Keep the title sharp, set dot spacing in pixels, and blend black-and-white dots with the original image.
---

# Make a halftone poster in Compose

Turn a portrait into a field of black ink dots with `EffectCollection.dots`.
In this poster, only the portrait passes through the shader. The title and
footer keep their solid colors and crisp edges.

![A black halftone portrait behind red lettering and a blue footer](../assets/showcase/ui-poster.png){ .shaderx-demo width=480 height=400 }

## Give the portrait its own layer

[Install ShaderX 0.2.0](../getting-started.md) in your Jetpack Compose or
Compose Multiplatform app. This smaller version of the [art print](../effects.md#recipe-poster)
uses the same filter settings. Pass a portrait `Painter`, an image description
and the poster title.

```kotlin
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debanshu.shaderlab.shaderx.compose.shaderEffect
import com.debanshu.shaderlab.shaderx.effect.impl.EffectCollection

@Composable
fun HalftonePoster(
    portrait: Painter,
    description: String,
    title: String,
    modifier: Modifier = Modifier,
) {
    val dots = remember {
        EffectCollection.dots(amount = 1f, cellSize = 7f)
    }
    Box(modifier.fillMaxWidth().aspectRatio(4f / 5f)) {
        Image(
            painter = portrait,
            contentDescription = description,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
                .clipToBounds()
                .shaderEffect(dots),
        )
        BasicText(
            text = title,
            style = TextStyle(color = Color(0xFFB91C1C), fontSize = 32.sp),
            modifier = Modifier.align(Alignment.BottomStart)
                .background(Color.White)
                .padding(12.dp),
        )
    }
}
```

The `Box` sets the poster size. Its first child fills that space and receives
the filter. The second draws the title on white so it stays readable over
both dark and light parts of the portrait.

## Choose the dot spacing and color blend

![A color landscape on the left and the same scene with seven-pixel halftone cells on the right](../assets/showcase/halftone.png){ .shaderx-demo width=960 height=300 loading=lazy }

Each square cell samples the brightness at its center. Darker samples produce
larger dots. The filter preserves the original alpha at each pixel, so a cutout
keeps its transparent edges.

- **The image looks unchanged.** `amount` defaults to `0f`. Set it to `1f`
  for full black and white, or try `0.65f` to retain some of the original color.
  The allowed range is `0f` to `1f`.
- **Small details disappear.** Lower `cellSize` from `7f` to `4f` to fit more
  dots across the face. The default is `8f`, and the range is `2f` to `64f`
  physical pixels. A 280-pixel-wide image fits 40 cells at `7f`. For consistent
  spacing in dp, convert with the current density and keep the result in range.

For a softer portrait with sharp dots, [chain a blur before the halftone](../effects.md#readme-gallery-recipes).
Reversing the order softens the dots themselves.

## Android fallback

The halftone shader requires Android API 33 or newer. On API 31–32,
`shaderEffect` leaves the portrait unfiltered and the title still appears.
Use [`onError`](../compose.md#handle-rendering-errors) if the app needs to
explain why a print preview is unavailable.
