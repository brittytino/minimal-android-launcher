+++
title = 'Differences to the original Launcher'
+++

# Notable changes compared to Finn's Launcher

T Launcher is a fork of [finnmglas's app Launcher](https://github.com/finnmglas/Launcher).
Here is an incomplete list of changes:
<!--The last commit of the original project is [340ee731](https://github.com/brittytino/launcher/commit/340ee7315293b028c060638e058516435bca296a)
The first commit of T Launcher is [cc2e7710](https://github.com/brittytino/launcher/commit/cc2e7710c824549c367d97a81a1646d27c6c8993),
which at the time was still intended as a patch for the launcher.
The decision to create a hard fork was made two years later.-->

- Additional gestures:
  - Back
  - V, Λ, <, >
  - Edge gestures: There is a setting to allow distinguishing swiping at the edges of the screen from swiping in the center.

- Compatible with [work profile](https://www.android.com/enterprise/work-profile/), so apps like [Shelter](https://gitea.angry.im/PeterCxy/Shelter) can be used.
- Compatible with [private space](https://source.android.com/docs/security/features/private-space)
- Support for [app widgets](https://developer.android.com/develop/ui/views/appwidgets/overview)
- Support for [pinned shortcuts](https://developer.android.com/develop/ui/views/launch/shortcuts/creating-shortcuts)
- Option to rename apps
- Option to hide apps
- Favorite apps
- New actions:
  - Toggle Torch
  - Lock screen
  - Open a widget panel
- The home button now works as expected.
- Improved gesture detection.

## Visual

- The wallpaper of the phone is shown and never changed. Optional fox wallpapers are only drawn on the home screen.
- All screens and dialogs are made of the same few components (`ui/components`).
- Rounded fonts (Fredoka and Nunito, bundled) which fit the companion, other fonts can be selected.
- Font Awesome Icons were replaced by Material icons.
- The gear button on the home screen was removed. A smaller button is shown at the top right when necessary.

- Default theme with a warm accent on night blue, matching light and black themes and tactile buttons.

## Companion and Fox Den

- A 3D fox lives on the home screen. It can be turned off in the settings.
  - Swipes work everywhere, including on the fox. A tap on it opens the Fox Den.
  - It falls asleep after a few seconds. After that nothing is rendered, so it doesn't use any power.
  - It doesn't move when animations are disabled in the system settings or when power saving is active.
  - Every rank gives it something new to wear.
- The fox is on every screen: it explains settings, widgets, licenses and even crashes. The app icon shows it as well, with a themed icon for Android 13+.
- Notes from the fox: when a focus session is complete and once in the evening. They are silent, and there are no others. The evening note can be turned off.
- The fox has something helpful to say: a greeting, the next alarm in the evening or a low battery. It says the same thing all day, so there is no reason to check.
- The Fox Den (action `command_center`) shows level, daily missions, badges, focus time and the apps opened most often.
- Points can only be earned by not using the phone: with focus sessions and by turning back from a delayed app.

## Less distraction

- Focus sessions have a planned duration and can be for anything: work, study, reading, family and friends, moving or resting.
- The delay in front of an app grows with every visit and resets at midnight.
- Focus sessions can start by themselves on chosen days (focus plan).
- Before a delayed app opens, a time limit can be set. When it is over, the launcher asks whether you are done.

## Search

- The search algorithm was modified to prefer matches at the beginning of the app name, i.e., when searching for `"te"`, `"termux"` is sorted before `"notes"`.
- The search bar was moved to the bottom of the screen.

## Technical

- Improved gesture detection.
- Different apps are set as the defaults.
- Package name was changed to `de.brittytino.android.launcher` to avoid clashing with the original app.
- Dropped support for API < 21 (i.e., pre Lollypop).
- Fixed some bugs.
- Some refactoring.

The complete list of changes can be viewed [here](https://github.com/brittytino/launcher/compare/340ee731...master).

---

[original-repo]: https://github.com/finnmglas/Launcher
[hack-font]: https://sourcefoundry.org/hack/

## Moving in and out

- The setup asks for everything which matters: wallpaper, gestures, tempting apps, notifications, home screen. Every step can be skipped.
- Settings and progress can be saved to a file and restored.
- A goodbye page helps to leave without losing anything.
