# LiquidAss (Android Jetpack Compose)

A standalone Android Jetpack Compose library (`com.shashwat.liquidass`) providing hardware-accelerated liquid-glass surfaces, paraxial lens refraction, dual-layer weighted frost, size-adaptive CoreAnimation-style tone mapping (`ios27Glass`), chromatic-dispersion lenses (`lens`), specular highlights, and elevation shadows using Android RuntimeShaders (`AGSL`, API 33+) with graceful fallback on API 26–32.

---

## Requirements

- **Android minSdk:** 26 (`AGSL` shaders & `RenderEffect` blur activate on API 33+ / Android 13+)
- **Jetpack Compose** + Kotlin 2.x + Java 21 toolchain

---

## Using This Library Without Publishing to Maven Central / pub.dev

You can consume `:liquidass` in any Android project in three ways:

### Option A — JitPack (Directly from GitHub)

1. Push the `liquidass/` folder (or this repository) to GitHub and create a release tag (e.g. `v1.0.0`).
2. In your project's `settings.gradle.kts`:
   ```kotlin
   dependencyResolutionManagement {
       repositories {
           google()
           mavenCentral()
           maven("https://jitpack.io")
       }
   }
   ```
3. In your app's `build.gradle.kts`:
   ```kotlin
   dependencies {
       implementation("com.github.Shashwat-CODING:liquidass:1.0.0")
   }
   ```

### Option B — Local Gradle Module (Copy `liquidass/` into your repo)

1. Copy the `liquidass/` directory into the root of your Android project.
2. Add `:liquidass` to `settings.gradle.kts`:
   ```kotlin
   include(":liquidass")
   ```
3. Depend on it in `app/build.gradle.kts`:
   ```kotlin
   dependencies {
       implementation(project(":liquidass"))
   }
   ```

### Option C — Git Submodule

```sh
git submodule add https://github.com/Shashwat-CODING/liquidass.git liquidass
```
Then include `:liquidass` in `settings.gradle.kts` and add `implementation(project(":liquidass"))` in `app/build.gradle.kts`.

---

## Quick Start

### 1. Record a Backdrop Layer

Wrap the scrolling/background content with `Modifier.layerBackdrop(backdrop)`:

```kotlin
import com.shashwat.liquidass.backdrops.layerBackdrop
import com.shashwat.liquidass.backdrops.rememberLayerBackdrop

val backdrop = rememberLayerBackdrop()

Box(Modifier.fillMaxSize()) {
    // Background content
    LazyColumn(
        Modifier
            .fillMaxSize()
            .layerBackdrop(backdrop)
    ) {
        // ...
    }

    // Floating Liquid Glass bar on top
    LiquidPill(backdrop = backdrop, modifier = Modifier.align(Alignment.BottomCenter))
}
```

### 2. Draw a Liquid Glass Surface (`ios27Glass`)

```kotlin
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shashwat.liquidass.Backdrop
import com.shashwat.liquidass.drawBackdrop
import com.shashwat.liquidass.effects.Ios27GlassLook
import com.shashwat.liquidass.effects.blur
import com.shashwat.liquidass.effects.ios27Glass

@Composable
fun LiquidPill(backdrop: Backdrop, isDark: Boolean = true, modifier: Modifier = Modifier) {
    val look = remember(isDark) {
        Ios27GlassLook(
            materialFace = true,
            saturation = if (isDark) 1.4f else 2.1f,
            thickness = 32f,
            refractiveIndex = 1.24f,
            lightFromTop = !isDark,
            rimLight = if (isDark) 1.15f else 1f,
            rimShade = 1f,
            rimShadeEnds = if (isDark) 0f else 0.3f,
            bodyShade = if (isDark) 0.55f else 0f,
            frostRadius = 8f,
            frostOpacity = if (isDark) 0.65f else 0.5f,
            frostClamp = if (isDark) -0.45f else 0.4f,
            blurWeight = if (isDark) 2.5f else 0.8f,
            edgeAbsorption = 0.035f,
        )
    }

    Box(
        modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { CircleShape },
                backdropScale = 0.75f,
                effects = {
                    val blurPx = 0.6.dp.toPx() * contentScale
                    if (blurPx > 0f) blur(blurPx)
                    ios27Glass(
                        glassColor = if (isDark) Color(0x1FFFFFFF) else Color(0x87F8F8F8),
                        look = look,
                        isDark = isDark,
                    )
                },
            )
    ) {
        // Foreground content
    }
}
```

### 3. Chromatic Dispersion Lens (`lens`)

For interactive lenses (e.g. a dragged selection pill over a navigation bar):

```kotlin
Modifier.drawBackdrop(
    backdrop = combinedBackdrop,
    shape = { CircleShape },
    backdropScale = 0.75f,
    effects = {
        lens(
            refractionHeight = 10.dp.toPx(),
            refractionAmount = 10.dp.toPx(),
            depthEffect = true,
            chromaticAberration = true,
            dispersion = 0.25f,
        )
    },
)
```

---

## Performance Tips

- Pass `backdropScale = 0.5f` to `0.75f` on `Modifier.drawBackdrop(...)` to run blur and shader effects at a reduced buffer scale while preserving crisp edges.
- Use `fpsLimit` on `drawBackdrop` if you want to cap backdrop re-recording frequency during continuous animations.
- Only compose transient/interactive lenses while active so `LayerBackdrop` stops recording when idle.

---

## License & Attribution

Licensed under the Apache License, Version 2.0 (see [LICENSE](LICENSE)).  
Attribution details for upstream work are listed in [NOTICE](NOTICE).
