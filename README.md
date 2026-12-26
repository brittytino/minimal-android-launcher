<!-- Shields from shields.io -->
[![][shield-release]][latest-release]
[![GitHub Downloads](https://img.shields.io/github/downloads/brittytino/minimal-android-launcher/total?style=flat&label=Downloads)][latest-release]
[![Android CI](https://github.com/brittytino/minimal-android-launcher/actions/workflows/android.yml/badge.svg)](https://github.com/brittytino/minimal-android-launcher/actions/workflows/android.yml)
[![][shield-license]][license]
[![GitHub Stars](https://img.shields.io/github/stars/brittytino/minimal-android-launcher?style=flat)][repo]

# T_Launcher

**Minimal. Efficient. Unapologetic.**

T_Launcher is a sophisticated Android home screen designed to eliminate distractions and enforce productivity. It is strict by design, prioritizing user focus over endless customization.

> **T Launcher is a continuation and significant rework of the unmaintained project originally created by Finn Glas. While inspired by the original architecture, the current codebase introduces substantial changes in design, enforcement logic, and user experience.**

<p align=center>
  <img src=docs/screenshots/1.jpeg alt="Home Screen" width=23%>
  <img src=docs/screenshots/3.jpeg alt="App Menu" width=23%>
  <img src=docs/screenshots/2.jpeg alt="Settings" width=23%>
  <img src=docs/screenshots/4.jpeg alt="Focus Mode" width=23%>
</p>
<p align=center>
  <img src=docs/screenshots/5.jpeg alt="Fox Den" width=23%>
  <img src=docs/screenshots/6.jpeg alt="Launch Delay" width=23%>
  <img src=docs/screenshots/7.jpeg alt="Focus Session" width=23%>
  <img src=docs/screenshots/8.jpeg alt="Fox Wallpapers" width=23%>
</p>

## Philosophy

T_Launcher is not built to satisfy every user request. It is a tool with a specific opinion on how a smartphone should be used: **as a utility, not a slot machine.**

*   **Strict by Design:** Features that encourage mindless scrolling or clutter are intentionally omitted.
*   **Focus First:** Every design decision is measured against its ability to keep the user focused.
*   **Utility over Vanity:** Aesthetics serve the function of readability and calm, not decoration.

**For a deeper dive into the "why" behind T_Launcher, read the official developer's perspective: [T_Launcher Blog Post](https://www.tinobritty.in/blog/t-launcher)**

## Project Status: Phases

We follow an Evolutionary Agile approach.

*    **Phase 1: Core Stability** (App launch pipeline, Focus Mode enforcement, State persistence)
*    **Phase 2: UX Hardening** (We are here - Navigation correctness, Lock states, Error flows)
*    **Phase 3: Opinion Freeze** (Locking down the feature set)
*    **Phase 4: Contributor-Friendly** (Opening up for broader community maintenance)

## Key Features

*   **Focus Enforcement:**
    *   **Focus Mode:** Strict 15-minute cooldowns, blocked apps, and intentional friction.
    *   **Focus Plan:** Focus time which starts by itself on the days you choose.
    *   **Launch Delays:** Customizable pauses (5 seconds to 5 minutes) before opening problematic apps.
    *   **Growing Delay:** Every visit to a delayed app costs more time than the last one.
    *   **Time Limits:** Decide how long you want to stay before the app opens, and be reminded when the time is up.
*   **A Companion Which Likes It Quiet:**
    *   **The Fox:** A 3D fox lives on your home screen. It waves when you come back, meditates while you focus and falls asleep when you leave the phone alone.
    *   **For Everyone:** Presets for work, study, reading, family time, exercise and rest. Large text is supported, and phones which can't keep up get a still image.
    *   **Fox Den:** Levels, daily missions, badges and streaks. Points are only given for focus sessions and for turning back, never for opening or tapping anything.
    *   **Your Wallpaper or Mine:** The launcher never changes your phone's wallpaper. Five fox wallpapers can be shown behind the home screen instead.
    *   **One Design:** Every screen, sub-screen and dialog looks and works the same, in dark, black and light.
*   **From Moving In to Goodbye:**
    *   **Guided Setup:** Wallpaper, gestures, tempting apps and notifications in a few skippable steps.
    *   **Backup:** Save and restore settings, gestures, delays and progress as a file.
    *   **Goodbye Page:** Leave without losing anything.
*   **Developer Tools:**
    *   **LeetCode Integration:** Built-in dashboard to track daily coding consistency.
    *   **Heatmap & Stats:** Visual progress tracking directly on your home screen.
*   **Minimalist Interface:**
    *   **Timebomber Clock:** High-visibility time awareness.
    *   **Calm Home:** No icons, just the time, your companion and one button to focus. During a focus session only the allowed apps are listed.
    *   **Universal Search:** Instant app access via gestures.
*   **Privacy:** 100% Open Source, Zero Trackers, Offline-first.

## Download

### Direct Download (Recommended)

<a href=https://github.com/brittytino/minimal-android-launcher/releases/latest>
  <img src=https://img.shields.io/badge/Download%20APK-Latest%20Release-success?style=for-the-badge&logo=android alt=Download APK height=60>
</a>

**Requirements:** Android 6.0 (API 23) or higher.

## Documentation

Comprehensive documentation can be found in the [docs/](docs/) directory.

*   [Installation Guide](INSTALL.md)
*   [Build Instructions](docs/build.md)
*   [Changes from Original](docs/changes-fork.md)

## Contributing

We welcome contributions that align with the project's philosophy. Please read the [Contributing Guidelines](CONTRIBUTING.md) **before** opening an issue or PR to understand our strict feature policy.

## License

Distributed under the MIT License. See LICENSE for more information.

---

  [repo]: https://github.com/brittytino/minimal-android-launcher
  [toolate]: https://toolate.othing.xyz/projects/brittytino-launcher/
  [latest-release]: https://github.com/brittytino/minimal-android-launcher/releases/latest
  [shield-release]: https://img.shields.io/github/v/release/brittytino/minimal-android-launcher?style=flat
  [shield-license]: https://img.shields.io/badge/license-MIT-007ec6?style=flat
  [license]: https://github.com/brittytino/minimal-android-launcher/blob/main/LICENSE

