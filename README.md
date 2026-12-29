# Color Invert for Android

Fast, 100% offline optical and color inversion studio built with **Kotlin** and **Jetpack Compose** (Material 3). Zero internet permission, zero analytics, zero ads, and zero Google Play Services dependencies.

- **Web Studio:** https://colorinvert.online/
- **Privacy Policy:** https://colorinvert.online/android-privacy/
- **Package ID:** `com.colorinvert.studio`
- **License:** MIT
- **Download APK:** [GitHub Releases](https://github.com/color-invert/color-invert-android/releases) | [Add to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.colorinvert.studio%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fcolor-invert%2Fcolor-invert-android%22%2C%22author%22%3A%22Color%20Invert%22%2C%22name%22%3A%22Color%20Invert%22%7D)

## Features
- **Photo Lab & Creative Darkroom:** Live Split Curtain and circular X-Ray Spotlight Lens, Full RGB Negative (`255 - C`), Hue-Preserving Dark Mode, Rec. 709 Grayscale, C-41 Color Film (per-channel orange mask removal), B&W Film, Sabattier Solarize, Prussian Blue Cyanotype, Thermal IR, and custom Duotone.
- **Histogram & Palette Tools:** Real-time 64-bin RGB histogram, 5-color dominant palette extractor (tap to copy inverted HEX), Before/After Split Card export, MediaStore saving (`Pictures/ColorInvert`), Gallery Photo Picker (`PickVisualMedia`), Camera capture, and Android Share Sheet receiving (`ACTION_SEND`).
- **Colors & WCAG 2.1 Accessibility:** Simultaneous RGB inverse, OKLCH perceptual lightness flip (`1 - L`), and 180-degree hue complement with HEX/RGB/HSL/OKLCH copy, plus one-tap WCAG AA (`4.5:1`) and AAA (`7:1`) OKLCH auto-fix.
- **Color Blindness Simulator:** 8 Machado (2009) linear-RGB vision profiles with 0% to 100% severity control and Full / Split comparison.
- **Negative Afterimage Illusion Lab:** 15-second Spanish Castle optical illusion generator with 2-panel PNG card export.

## Build from Source
Requirements: JDK 17 and Android SDK (API 36).

```bash
./gradlew testDebugUnitTest assembleRelease
```

## Privacy
The app requests no `INTERNET` permission. All pixel math, histograms, film normalization, OKLCH conversions, and CVD matrices run strictly in local RAM on your device.
