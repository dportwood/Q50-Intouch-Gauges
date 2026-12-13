# Build plan and status

## Goal

A gauge app for the lower InTouch screen (2014–2019 Q50, 2017–2019 Q60, installed through App Garage) with Apple-style widgets on carbon backgrounds, plus a Data Explorer that turns any vehicle signal into a gauge.

## Platform questions (Milestone 0): answered

| Question | Answer | Source |
|---|---|---|
| Android version | Customised **Android 2.3.7, API 10, x86**, running as a guest inside the unit's Linux | bugjosh/appgarage-dash, czpeanut/q50-app |
| Car data | About 39 Android sensors, `VS_ID_*`, vendor Ygomi, types 12–50; permission `com.ygomi.permission.IVI_CAN_READ` | same |
| Packaging | `.epk` v2: APK AES-256-CBC encrypted under a random key, which is RSA-encrypted to the unit's public OBU certificate. No signature. | bugjosh/appgarage-dash; header checked against a working `.epk` |
| Screen | 800 × 480 landscape on the lower display | community apps |
| Usable while driving | `ivi.isDistractive="false"` in the manifest | bugjosh/appgarage-dash |
| Storage | Only the app's private folder is writable. The USB stick is read-only to apps. | czpeanut/q50-app |

**Q50 Probe** (`probe/`) confirms all of this on your own unit in one screen.

## Architecture

```
app/src/com/q50intouch/gauges/
  core/      pure Java: Gfx drawing interface, Vehicle (signals, rates, history, min/max),
             Units, Spring smoothing, Settings, PerfTimer, Simulator, Textures, Draw widget kit, App
  screens/   Home, Engine, Race HUD, Chassis, Vehicle, Timer, Data Explorer, Settings
  android/   MainActivity (sensors), GaugeView (30 fps loop, scaling, touch), AndroidGfx (Canvas), PrefsStore
probe/       Q50 Probe: read-only diagnostic report, reuses the core and AndroidGfx
tools/       EpkTool (.epk builder + self-test), preview/ (Java2D renderer, screenshots, icons), test/ (tests)
build.ps1    tests -> icons -> javac (android-10 bootclasspath) -> d8 -> aapt -> zipalign -> apksigner -> .epk
```

**Key choices**

- **Java, no libraries, `Canvas` drawing:** this runs on Android 2.3. Compiling against the API 10 `android.jar` as the boot classpath means nothing newer can compile.
- **One drawing interface for car and PC:** every screen renders on a PC through Java2D. That gives real screenshots and a UI smoke test without the car.
- **Immediate-mode UI:** screens draw and register tap targets each frame. Touches resolve against the last frame drawn.
- **Smoothing:** values move on a critically damped spring (no overshoot). Rings sweep once when the app opens (can be turned off).
- **Background cached:** the carbon texture, sheen and vignette are drawn once into a bitmap, so each frame costs one bitmap copy plus the widgets.
- **Honest data:** values are an en dash until a signal arrives. Demo data only runs when the unit has no vehicle sensors at all, and is labelled.

## Milestones

| # | Milestone | Status |
|---|---|---|
| M0 | Platform discovery and probe app | **Done.** Answers from community work; Q50 Probe built. |
| M1 | Skeleton, design kit, simulated data | **Done.** |
| M2 | Core screens on real sensor data | **Built.** Needs an in-car check. |
| M3 | Data Explorer and "Show on Home" mapping | **Built.** Lists sensors, not raw CAN, which apps can't see. |
| M4 | Chassis, Vehicle, Timer | **Built.** 54 tests cover scalings, the timer and UI taps. |
| M5 | Packaging and beta | **`.epk` files built.** Next: install in a car, then testers on other engines. |

## Testing

- `tools/test/Tests.java`: units, scaling, spring, timer (0–60, quarter mile, braking, history), and a UI smoke test that draws every screen and taps the rail, Data Explorer and Settings.
- `tools/EpkTool.java selftest`: build and decrypt round trip with a throwaway RSA-1024 key.
- `build.ps1 -Previews`: renders all screens to PNG at 800 × 480.
- **In the car (to do):** install from USB, check each gauge against the factory gauges, cold start and warm-up, ignition cycle, frame rate.

## Rules for the project

- No Infiniti or Nissan logos or trademarks in the app UI.
- Nothing copied from other App Garage apps (code, images or layouts). Facts such as sensor numbers and the file format are credited.
- Read-only: the app never writes to the car.
- Signing keys stay out of the repo.
