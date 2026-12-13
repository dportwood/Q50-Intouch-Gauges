# Q50 InTouch Gauges

A gauge app for the lower InTouch screen in 2014–2019 Infiniti Q50 and 2017–2019 Q60. It has carbon-fibre backgrounds and clean, Apple-style widgets that match CarPlay on the upper screen. It reads the car's own sensors: no OBD dongle, no phone.

> **Status: v1.1.0 built, not yet tested in a car.** The app and a diagnostic **Q50 Probe** app build to `.epk` files that App Garage can install. Everything except the car itself has been checked: 54 unit and UI tests pass, the `.epk` format is verified, and every screen has been rendered on a PC. See [what still needs a car](#what-still-needs-a-car).

![Dashboard](docs/screenshots/1-home.png)

The dashboard's main gauge is an **HP and torque meter**: outer ring horsepower, inner ring torque, with session peaks. It uses the car's torque and power signals. When the car sends only one of them, the other is calculated (hp = torque × rpm ÷ 5252) and the card says **Calculated**. Pick your engine (VQ37, VR30 or 2.0t) in Settings to scale the rings and set the shift light.

## Screens

These are the real app, rendered on a PC from the built-in demo drive at the head unit's 800 × 480.

| | |
|---|---|
| ![Engine](docs/screenshots/2-engine.png) **Engine:** oil temp and coolant rings with min/max, plus oil pressure on cars that send it (torque on the VQ37, which has no sender), and RPM, power and throttle sparklines | ![Race HUD](docs/screenshots/3-race-hud.png) **Race HUD:** shift lights, a huge gear number, speed, RPM and a traction bar |
| ![Chassis](docs/screenshots/4-chassis.png) **Chassis:** G-force circle with a trail, steering angle, brake and throttle, and estimated wheel slip ([how](#wheel-slip)) | ![Vehicle](docs/screenshots/5-vehicle.png) **Vehicle:** tire pressures with low warnings, odometer, range, fuel, parking brake, gear, lighting |
| ![Timer](docs/screenshots/6-timer.png) **Timer:** 0–60, 60–130, ¼ mile and 60–0, with a speed curve and your last five runs | ![Data Explorer](docs/screenshots/7-explorer.png) **Data Explorer:** every signal the head unit offers, live, with its rate and range. Pick one, scale it, and show it as the big gauge on Home. |
| ![Settings](docs/screenshots/8-settings.png) **Settings:** engine (VQ37, VR30, 2.0t), carbon twill, forged carbon, brushed graphite or black, five accent colours, units, shift point, tire target | ![Forged carbon](docs/screenshots/bg-forged.png) **Forged carbon** background |

When the head unit has no vehicle sensors at all (a PC, an emulator), the app runs a demo drive and shows a **DEMO** badge in the left rail. If the sensors exist but send nothing, it shows **NO DATA** instead and never invents readings.

## Wheel slip

![Launch with wheelspin](docs/screenshots/9-launch-chassis.png)

The head unit sends no individual wheel speeds and no AWD data, so slip is **estimated**, two ways:

- **Speed against the G-sensor.** The speed signal comes from the wheels; the G-sensor measures how fast the car really accelerates. When the wheels spin, speed climbs faster than the G-force allows, and the gap is the slip. The sensor's offset is learned while you wait at the line, so a sloped start doesn't read as slip.
- **RPM against speed in manual gears 3–7.** The app learns each gear's rpm-per-mph while you cruise, then flags rpm running ahead of speed. This catches slip if the speed signal comes from the undriven wheels. 1st and 2nd are skipped because the torque converter slips there.

The larger estimate is shown as **Grip** (under 4%), **Slip** or **Wheelspin** (12% and up) on Chassis and the Race HUD, and each timed run records its peak slip. Spin also inflates the speed signal, so a run with heavy wheelspin times slightly quick. These are estimates to check against a real launch.

## Install

You need a USB stick formatted **FAT32**.

1. Copy **`q50gauges.epk`** (and optionally **`q50probe.epk`**) to the **root** of the stick.
2. In the car, start the engine and wait for InTouch to finish **Loading all apps** (up to a minute).
3. Plug the stick into the InTouch USB port. If it asks about voice recognition data for a music device, choose **No**.
4. On the lower screen, open **App Garage** (press the right arrow once on the main screen), then **App Garage Settings › Install Apps via USB**.
5. Pick **Q50 Gauges** (and **Q50 Probe**), confirm **Install**, and don't pull the stick until it says the install is complete.
6. Open **Q50 Gauges** from App Garage or its home-screen shortcut.

**Updating:** each build gets a higher version number, so App Garage offers it as an update. Updates must be signed with the same key (see [Build](#build)). If you lose the key, uninstall the old app first.

**Try the probe first.** Q50 Probe changes nothing and sends nothing. It lists your unit's Android version, screen, whether the car-data permission was granted, and every vehicle sensor with live values. If gauges ever look wrong, photograph its screens and open an issue.

## Build

On Windows with JDK 17+ and the Android SDK (`build-tools;34.0.0`, `platforms;android-10`):

```powershell
.\build.ps1 -Previews
```

This runs the tests, compiles against the **Android 2.3 (API 10)** library so nothing newer can slip in, converts to Dalvik, packages, signs, and wraps both apps into `.epk` files in `dist\`. `-Previews` also renders every screen to `build\preview\`.

The first build creates a signing key in `%USERPROFILE%\.q50gauges\` (`release.jks` plus a password file). **Back them up.** Updates only install over the old app if they're signed with the same key. They're never committed.

## How it works

- **Platform:** the InTouch unit runs a customised **Android 2.3.7 (API 10, x86)** that hosts App Garage.
- **Car data:** the unit exposes about 39 CAN signals as standard Android sensors (`VS_ID_*`, vendor Ygomi, types 12–50). Reading them needs `com.ygomi.permission.IVI_CAN_READ`, which Android 2.3 grants at install. See [docs/CAN-DATA.md](docs/CAN-DATA.md).
- **Packaging:** an `.epk` is the APK, AES-encrypted under a random key, with that key RSA-encrypted to the head unit's public OBU certificate. There's no signature, so the public certificate in [`keys/`](keys) is all that's needed. [`tools/EpkTool.java`](tools/EpkTool.java) builds them. Its output has the same header layout as a working third-party `.epk`, and a round-trip self-test with a throwaway key decrypts it back to the original APK.
- **Code:** all screens are written against a small drawing interface ([`Gfx`](app/src/com/q50intouch/gauges/core/Gfx.java)), drawn on an Android `Canvas` in the car and with Java2D on a PC. That's how the screenshots above are made.

More detail: [build plan](docs/PLAN.md) · [CAN data](docs/CAN-DATA.md) · [design](docs/DESIGN.md) · [original mockups](mockups/index.html).

## What still needs a car

These can't be checked without a car:

- **Install:** whether App Garage on your firmware accepts the `.epk`. It uses the same public certificate as the community apps that install on V37 units.
- **Sensors:** which sensors your car sends. Scalings were calibrated on a VR30 (3.0t). On the VQ37 the torque and power signals still need checking against a dyno sheet or the factory Driving Performance screen.
- **Performance:** frame rate on the head unit's x86 CPU. The app targets 30 fps and caches the background.
- **Ethanol content:** a flex-fuel sensor wired into the ECU (for example on the evap purge input) is read by the ECU only; the head unit never receives it, so the app can't show it. Q50 Probe reports whether apps can use Bluetooth, the one possible route to an OBD adapter that could read it.

## Credits

- **[bugjosh/appgarage-dash](https://github.com/bugjosh/appgarage-dash)** (MIT) worked out the App Garage `.epk` format, the sensor API and the manifest flags. It also published the public OBU certificate included here ([licence](third_party/LICENSE-appgarage-dash.txt)).
- **[czpeanut/q50-app](https://github.com/czpeanut/q50-app)** and **[Chudy3122/Fifi-Sensor](https://github.com/Chudy3122/Fifi-Sensor)** measured the sensor list and the unit's storage limits on real cars.
- **[Inter](https://rsms.me/inter/)** by Rasmus Andersson, SIL Open Font License ([licence](app/assets/fonts/Inter-OFL.txt)).

The code in this repo is original. No code, images or layouts were copied from other App Garage apps.

## Not affiliated

This is an independent hobby project, for use on **a vehicle you own**, at your own risk. It isn't affiliated with Infiniti, Nissan, Ygomi or the makers of other App Garage apps. Don't let a screen distract you from driving. Timed runs are for a closed course only.
