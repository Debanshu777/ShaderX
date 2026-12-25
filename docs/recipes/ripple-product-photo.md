---
title: Water ripple effect on a product photo in Compose
description: Apply ShaderX RippleEffect to a product photo, keep the price sharp, and tune ring spacing, falloff and motion in Jetpack Compose or Compose Multiplatform.
---

# Add a water ripple to a product photo in Compose

Apply `RippleEffect` to the image so the water and bottle move together while the
price and purchase button stay still. Rings continually spread from the center
of the image layer. Tapping the photo won't move their origin.

![Orange bottle and water rippling beside a stationary price and Add to bag button](../assets/showcase/ui-ripple-product.gif){ .shaderx-demo width=480 height=400 }

## Filter only the photo

[Install ShaderX 0.2.0](../getting-started.md#gradle-dependency) and pass in a
decoded `ImageBitmap` and a formatted price. The example uses the
[illustration's ripple settings](../effects.md#recipe-ripple-product) with a
square crop and places the price below the photo.

```kotlin
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.debanshu.shaderlab.shaderx.compose.shaderEffect
import com.debanshu.shaderlab.shaderx.effect.impl.RippleEffect

@Composable
fun ProductPhotoWithPrice(
    photo: ImageBitmap,
    photoDescription: String,
    price: String,
    modifier: Modifier = Modifier,
    showRipple: Boolean = true,
) {
    val ripple = remember {
        RippleEffect(
            frequency = 24f,
            decay = 1.4f,
            speed = 1f,
            amplitude = 0.025f,
        )
    }
    Column(modifier) {
        Image(
            bitmap = photo,
            contentDescription = photoDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp))
                .shaderEffect(if (showRipple) ripple else null),
        )
        BasicText(text = price)
    }
}
```

The outer clip keeps the distorted pixels inside the rounded corners. Add the
purchase button alongside `BasicText` in the `Column`. Putting the shader on the
`Column` would distort the price and button and shift the center of the rings.

## Tune the rings

The shader measures distance in fractions of the layer's width and height. A
square crop gives circular rings. A wide banner stretches them into ovals.

- **Reduce label distortion.** `amplitude` ranges from `0.001f` to `0.1f` as a
  fraction of each dimension. On a 400 × 400 px layer, `0.025f` allows up to
  10 px of displacement per axis. Try `0.01f` if the label bends too much.
- **Fit more rings.** Increase `frequency` for tighter spacing. Its range is
  `1f` to `30f` radians per unit of normalized distance.
- **Keep the edges calmer.** Raise `decay` to weaken the ripple farther from
  the center. Its range is `0.5f` to `8f`.
- **Change the pace.** `speed` ranges from `0.1f` to `5f` radians per second.
  At `1f` the pattern repeats about every 6.28 seconds.

## Motion and Android fallback

`shaderEffect` advances time automatically. Pass `showRipple = false` for the
original photo when the user prefers reduced motion. Setting `animate = false`
on `RippleEffect` instead holds a distorted frame at the supplied `time` in
seconds (default `0f`). For pause and resume at the same point, use
[controlled playback](../compose.md#controlled-playback-in-development).

On [Android API 33+](../platforms.md#android-requirements), Ripple uses AGSL.
On API 31–32 the animation session is unavailable, so the modifier leaves the
photo visible without distortion. Use [`onError`](../compose.md#handle-rendering-errors)
to report a failed session.
