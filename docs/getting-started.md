---
title: Install ShaderX in Jetpack Compose or Compose Multiplatform
description: Add ShaderX with Gradle, test native blur and AGSL on Android, or filter a photo in commonMain with a Compose modifier. Includes a version catalog example.
---

# Install ShaderX and apply your first shader { #how-to-add-shaders-to-compose-multiplatform }

Start with an existing Compose app. Add [ShaderX 0.2.0](index.md#releases-and-development-docs)
from Maven Central and apply `Modifier.shaderEffect` to the content you want to
filter. No application initialization is required.

- [Jetpack Compose on Android](#jetpack-compose) — check the result on a device or emulator without adding image assets.
- [Compose Multiplatform](#compose-multiplatform) — filter a photo in `commonMain` for Android, iOS, desktop or WebAssembly.

## Requirements

- **Android** requires `minSdk` 31+ and `compileSdk` 35+. The AAR contains Java 17 bytecode. Native blur works from API 31. Runtime shaders, animation sessions and procedural backgrounds require API 33+. Check the [Android requirements](platforms.md#android-requirements) for dependency constraints.
- **Multiplatform** projects need a [supported target](platforms.md). For web apps use Kotlin/Wasm (`wasmJs`). There is no separate Kotlin/JS artifact.
- **Library builds** use Kotlin 2.3.21 and Compose Multiplatform 1.10.3. Other combinations have no compatibility guarantee here. Use JDK 21 when building this repository.

## Gradle dependency

Check that your project's `settings.gradle.kts` includes these repositories. Then
choose the dependency block for your module.

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

### Jetpack Compose on Android { #jetpack-compose }

In `app/build.gradle.kts`, check that `compileSdk` is at least 35 and `minSdk`
is at least 31. Add the dependency to the app module and sync Gradle.

```kotlin
dependencies {
    implementation("io.github.debanshu777:shaderx:0.2.0")
}
```

Paste this function into an Android Kotlin file and call `ShaderCheck()` inside
your activity's existing `setContent { ... }` block.

```kotlin
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.debanshu.shaderlab.shaderx.compose.shaderEffect
import com.debanshu.shaderlab.shaderx.effect.impl.GrayscaleEffect
import com.debanshu.shaderlab.shaderx.effect.impl.NativeBlurEffect

@Composable
fun ShaderCheck() {
    val effect = if (Build.VERSION.SDK_INT >= 33) {
        GrayscaleEffect()
    } else {
        NativeBlurEffect(radius = 8f)
    }
    Box(
        Modifier.size(112.dp)
            .shaderEffect(effect)
            .padding(16.dp)
            .background(Color.Blue, CircleShape),
    )
}
```

Run the app on a device or emulator. On **API 33+**, AGSL turns the blue circle
gray. On **API 31–32**, the example explicitly selects native blur, so the
circle stays blue with a soft edge. Replace `effect` in `.shaderEffect(effect)`
with `null` to see the original sharp blue circle.

Keep `.background` after `.shaderEffect` so the circle is inside the filtered
layer. If you request an unsupported runtime effect directly, the modifier
leaves the original content visible and can [report the error](compose.md#handle-rendering-errors).
It never chooses blur automatically.

### Compose Multiplatform { #compose-multiplatform }

In the shared module's `build.gradle.kts`, add ShaderX to `commonMain` and sync Gradle.

```kotlin
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("io.github.debanshu777:shaderx:0.2.0")
        }
    }
}
```

If the module includes unsupported targets, put ShaderX in an intermediate
source set shared only by the supported targets. Then [apply grayscale to a photo](#apply-a-grayscale-effect).

### Version catalog

As an alternative to the literal dependency, add to `gradle/libs.versions.toml`:

```toml
[versions]
shaderx = "0.2.0"

[libraries]
shaderx = { module = "io.github.debanshu777:shaderx", version.ref = "shaderx" }
```

Then use `implementation(libs.shaderx)` in the same dependency block. Merge these entries into existing sections rather than duplicating the `[versions]` and `[libraries]` headers.

## Apply a grayscale effect

Place this composable in `commonMain` (or your Android app). Pass a `Painter` from your existing resource or image-loading code:

```kotlin
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import com.debanshu.shaderlab.shaderx.compose.shaderEffect
import com.debanshu.shaderlab.shaderx.effect.impl.GrayscaleEffect

@Composable
fun GrayscalePhoto(painter: Painter, modifier: Modifier = Modifier) {
    Image(
        painter = painter,
        contentDescription = "Photo with a grayscale effect",
        modifier = modifier.shaderEffect(GrayscaleEffect(intensity = 1f)),
    )
}
```

Use a color photo and give the image a nonzero layout size. You should see a
black-and-white image on iOS, desktop, Wasm and Android API 33+. On Android
API 31–32 the original colors remain visible. Set `intensity = 0.5f` to blend
the original colors with grayscale, or pass `null` as the effect to disable it.

For animated built-ins, the same modifier owns and closes its animation session. For example, replace `GrayscaleEffect(...)` with `WaveEffect(amplitude = 16f, frequency = 9f)` from the same package. Pass the effect directly; use a [scoped factory](compose.md#scope-the-shader-cache) when a screen should release its compiled cache on disposal.

For phase-preserving pause/resume, seeking, shared time or explicit live-input revisions, use [`rememberShaderPlayback` and `controlledShaderEffect`](compose.md#controlled-playback-in-development).
The host supplies visibility/lifecycle and reduced-motion policy. This additive path keeps time
independent of native session replacement; existing `shaderEffect` timing remains unchanged.

## Add an existing image loader or backdrop

Apply ShaderX to the pixels drawn by your existing image composable. For asynchronous loading,
retain loader state and playback above loading/success/error presentation. The
[Coil and Haze guide](ecosystem.md) links complete consumer recipes with exact optional
dependency pins, source/foreground boundaries and ownership.

## Apply a shader to the background only

`shaderEffect` transforms the content inside its drawing layer. Applying it to a container also affects that container's text and child UI. To keep the foreground unchanged, draw an affected background as a separate child, then place the foreground above it:

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.debanshu.shaderlab.shaderx.compose.shaderEffect
import com.debanshu.shaderlab.shaderx.effect.impl.GradientEffect

@Composable
fun GradientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .shaderEffect(GradientEffect(intensity = 1f))
                .background(Color.White),
        )
        content()
    }
}
```

This recipe filters an existing content layer. For source-free pixel generation, use the [dedicated procedural background modifier](compose.md#procedural-backgrounds-in-development). It works in an empty sized Box and leaves foreground children unchanged. A content-dependent effect such as `GradientEffect` cannot be converted to a source-free background by omitting its input.

Give the outer container a size through its modifier or foreground content. The white background supplies opaque pixels for `GradientEffect` to tint; an empty transparent layer has no visible pixels to transform. Keep `.shaderEffect(...)` before `.background(...)` so the background is drawn inside the affected layer. For an ordinary static gradient, Compose's built-in `Brush` is sufficient; use a shader when its pixel calculations or distortion are needed.

## Next steps

Choose another effect in the [catalog](effects.md), learn about [animation and error handling](compose.md), or run the [ShaderLab gallery](samples.md#shaderlab). Check [operation-specific capabilities](platforms.md#operation-queries-in-development) and choose an [explicit static fallback](compose.md#choose-an-explicit-static-fallback).

## Try custom authoring { #try-authoring-in-development }

Start with the [migration and onboarding guide](migration.md) for complete minimal/editable
effects, strict versus legacy semantics, controlled playback and caller-rebound saved inputs.
For changes beyond the release, [build a local artifact](contributing.md#try-the-library-in-another-project)
under a unique validation coordinate.

The local ShaderLab sample includes a custom shader workbench: open it from the gallery,
choose Warm tint and use **Run shader**. Source, typed schema fields and bindings stay editable
after failures; preview and SDK code identify the last successful rendered revision. Generated
Kotlin uses the same documented API. See [the sample journey](samples.md#author-a-custom-shader-in-development).

ShaderX also supports on-screen ordered chains on Skia. Use the [Compose pipeline guide](compose.md#chain-effects) for static chains and shared playback; offline chain export remains unsupported.
