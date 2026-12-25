---
title: GPU shaders for Jetpack Compose and Compose Multiplatform
description: Try ShaderX in the browser, install the Kotlin library, and apply wave distortion, ripples or halftone dots to Compose UI on Android, iOS, desktop and Wasm.
---

# GPU shaders for Jetpack Compose and Compose Multiplatform { #shaderx-gpu-shader-effects-for-compose-multiplatform }

![ShaderX — a blue halftone flower, GPU shader effects for Kotlin and Compose Multiplatform](assets/shaderx-banner.webp){ .shaderx-banner width=1600 height=640 fetchpriority=high }

Animate text or images with `Modifier.shaderEffect(WaveEffect())`. ShaderX offers
[19 built-in effects](effects.md) through the same Kotlin API on Android, iOS,
JVM desktop and WebAssembly.

[Install ShaderX](getting-started.md){ .md-button .md-button--primary }
[Try the browser demo](sampler/){ .md-button }

## Animate a title

After adding ShaderX to your [Android app](getting-started.md#jetpack-compose)
or [shared module](getting-started.md#compose-multiplatform), call `WaveTitle()`
from a composable. The modifier animates the letters in place.

```kotlin
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.debanshu.shaderlab.shaderx.compose.shaderEffect
import com.debanshu.shaderlab.shaderx.effect.impl.WaveEffect

@Composable
fun WaveTitle() {
    val wave = WaveEffect(amplitude = 3f)
    BasicText(
        text = "High tide",
        style = TextStyle(fontSize = 32.sp),
        modifier = Modifier
            .shaderEffect(wave)
            .padding(4.dp),
    )
}
```

The inner padding gives the letters room to move. On Android, Wave uses
AGSL on API 33+ and leaves the text still on API 31–32.
iOS, desktop and WebAssembly use Skia.

## Effect recipes

- [Wave distortion](recipes/wave-distortion.md) animates a landscape and respects reduced motion.
- [Water ripples on a product photo](recipes/ripple-product-photo.md) keep the price and purchase controls legible.
- [A halftone poster](recipes/halftone.md) turns a portrait into ink dots while preserving the typography.

## See ShaderX in action

Open [Sampler](sampler/) to compare the original and filtered image or adjust wave
playback. In the [ShaderLab playground](playground/), you can tune effects, edit
shader source and change the order of filters.

[![Current ShaderLab browser walkthrough: Gallery, Source and Pipeline](assets/demos/shader_lab_web_current.gif){ .shaderx-demo width=640 height=480 loading=lazy }](playground/)

The [sample gallery](samples.md) includes current Sampler and ShaderLab browser walkthroughs, a live ASCII camera, and a scroll-driven movie carousel, with source code and run commands for each.

For the project's background, read the companion article, [Building GPU Shader Effects for Compose Multiplatform: From Scratch to ShaderX](https://medium.com/gitconnected/building-gpu-shader-effects-for-compose-multiplatform-from-scratch-to-shaderx-326659c4f47b). Use these guides for the current API and platform limitations.

## Start building

| I want to… | Start here |
| --- | --- |
| Add ShaderX to an app | [Installation and quickstart](getting-started.md) |
| Check my target platforms | [Platform support](platforms.md) |
| Choose an effect | [Effect catalog](effects.md) |
| Animate effects or handle errors | [Compose integration](compose.md) |
| Write an AGSL/SkSL shader | [Custom effects](custom-effects.md) |
| Process image bytes | [Image processing](image-processing.md) |
| Run an example | [Sample applications](samples.md) |
| Fix a setup problem | [Troubleshooting](troubleshooting.md) |
| Upgrade an existing integration | [Migration and readiness](migration.md) |
| Contribute a change | [Contributor guide](contributing.md) |

## Release documentation { #releases-and-development-docs }

These guides document **ShaderX 0.2.0**, including editable custom definitions, strict schemas,
controlled playback, collection effects, ordered Skia chains, procedural backgrounds,
data/child inputs, operation capabilities/fallback and bounded Skia export. Android native blur
works from API 31; AGSL effects require API 33. The library AAR requires minCompileSdk 35 and
uses Java 17 bytecode; contributors use JDK 21.

**Publication status:** [ShaderX 0.2.0](https://github.com/Debanshu777/ShaderX/releases/tag/v0.2.0)
is available on Maven Central. The
[official metadata](https://repo.maven.apache.org/maven2/io/github/debanshu777/shaderx/maven-metadata.xml)
and all expected Android, JVM, iOS, Wasm and root publication files were verified on
20 November 2026 (UTC). The [release verification](release-plan.md) records the source commit,
CI results and artifact checks. Library publication and documentation deployment are separate workflows.

[Stable release checklist](release-plan.md) · [Upgrade guide](migration.md) ·
[Changelog and earlier releases](https://github.com/Debanshu777/ShaderX/blob/main/CHANGELOG.md).
Feature history belongs in the changelog; upgrade differences belong in migration.

## Source and API reference

ShaderX was created by Debanshu Datta and is [open source on GitHub](https://github.com/Debanshu777/ShaderX) under the [Apache 2.0 license](https://github.com/Debanshu777/ShaderX/blob/main/LICENSE). Kotlin packages start with `com.debanshu.shaderlab.shaderx`; the Maven coordinates are `io.github.debanshu777:shaderx`.

Generate the full KDoc reference from your checkout:

```shell
./gradlew :shaderx:generateDocs
```

Open `shaderx/build/dokka/html/index.html`. See [contributor setup](contributing.md) for the required toolchain.
