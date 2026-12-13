# Build plan

## Goal

Build a gauge app for the lower InTouch screen (2014–2019 Q50 and Q60, installed through App Garage) with:

- the screens in [`mockups/`](../mockups): Home, Engine, Race HUD, Chassis, Vehicle, Timer, Data Explorer and Settings
- carbon-fibre backgrounds and Apple-style widgets that sit well under CarPlay on the upper screen
- a Data Explorer that finds new CAN channels and turns them into gauges without a code change

## What we know about the platform

| Fact | Source |
|---|---|
| Apps install from a FAT32 USB stick through **App Garage → Install Apps Via USB** | q50apps.com install guide |
| Apps ship as `.epk` files | q50apps.com, GTR Meter download |
| An `.epk` wraps an Android APK. `gtr.epk` starts with the magic `.epk` and version fields, then a 128-byte block (probably an RSA-1024 signature), then the inner name `gtr.apk`. The rest is encrypted (about 8.0 bits of entropy per byte). | Inspection of `gtr.epk` |
| Existing apps read speed, RPM, gear, boost, oil and coolant temperature, oil pressure, throttle, fuel flow, tire pressures, brake lights and turn signals with no OBD dongle | GTR Meter and Red Sport screenshots |
| 2020+ cars don't have App Garage | vqapps.net |

## Unknowns that block coding

These have to be answered first (Milestone 0):

1. **Packaging and signing.** How to turn an APK into an `.epk` that App Garage accepts. Who holds the key or tool? Ask the q50apps community (Discord) and AlexGarage.
2. **Vehicle data API.** How an App Garage app reads CAN data: a system service, a content provider, a vendor SDK jar, or a raw CAN socket. Red Sport's "AUTO FIND" boost setup suggests raw message access is possible.
3. **Android version.** This decides the UI toolkit. Jetpack Compose needs API 21+. Custom Views on `Canvas` work on anything.
4. **Screen.** We assume 800×480. Confirm the resolution, density and whether the app gets the whole screen.
5. **Permissions and lifecycle.** What happens on ignition off, when the app is backgrounded, and whether USB file writes are allowed (needed for Data Explorer logs).

**Discovery app:** the first thing to package is a one-screen probe. It prints `Build.VERSION`, the display metrics, every system service and content provider name, any `/dev/can*` nodes, and any vendor `.jar` on the classpath. Its output answers 2–4.

## Architecture

Kotlin, single Activity, one module per concern:

```
app/            Activity, navigation rail, screens
ui-kit/         RingGauge, BarGauge, Sparkline, FrictionCircle, ShiftLights,
                Card, CarbonBackground (twill, forged, brushed, black)
signals/        Signal model + decoder (DBC-like JSON), units, smoothing, peak/min/max
datasource/     VehicleDataSource interface
                ├─ SimulatedSource  (desktop + emulator, scripted drive)
                ├─ ReplaySource     (plays Data Explorer recordings)
                └─ InTouchSource    (real car, built once Milestone 0 is done)
explorer/       raw frame capture, per-ID rate, byte-change heat, recording to USB
```

**Key choices**

- **Rendering:** custom Views drawn on `Canvas`, driven by `Choreographer` at up to 60 fps. This works on any API level. Switch to Compose only if the probe reports API 21+.
- **Motion:** needles and rings move on a critically damped spring, for smooth motion that never overshoots, like Apple's system animations. The "needle sweep on open" setting uses the same spring.
- **Signals as data:** every channel is a JSON entry (`id`, `startBit`, `length`, `signed`, `endian`, `scale`, `offset`, `unit`, `min`, `max`, `redline`). The stock map ships in `assets/signals/`. Mappings made in Data Explorer are saved next to it and can be exported to USB. A new channel needs no code change.
- **Backgrounds:** carbon twill is a 20 px tile drawn once into a `BitmapShader`. Forged carbon is a pre-rendered noise texture. A light sheen gradient sits on top of both. Pure black is there for night driving.
- **Fonts:** Inter (SIL OFL) is bundled, with tabular figures (`tnum`) so numbers don't jitter.
- **Driver safety:** Data Explorer editing, Settings and timer setup lock above walking speed. Gauges stay readable. Timed runs show a "closed course only" notice.

## Screens and the data they need

| Screen | Channels | Data available |
|---|---|---|
| Home | boost, oil temp, coolant, gear, speed, RPM, throttle, intake air, fuel, range | Mostly read today. Intake air, fuel level and range need confirming. |
| Engine | boost, oil temp, coolant, intake air, oil pressure, battery V, trans fluid temp | Partly. The last three need confirming. |
| Race HUD | speed, gear, RPM, boost, oil, coolant, throttle | Read today |
| Chassis | lateral/longitudinal G, steering angle, brake pressure, yaw, 4 wheel speeds | Needs confirming. G can also come from speed change and yaw. |
| Vehicle | tire pressures, battery, oil change, outside air, odometer, doors, lights, drive mode | Tire pressures read today. The rest needs confirming. |
| Timer | wheel speed or vehicle speed, gear | Read today |
| Data Explorer | raw frames | Depends on the data API (Milestone 0) |
| Settings | none | n/a |

## Milestones

| # | Milestone | Done when |
|---|---|---|
| M0 | **Platform discovery** | The probe app installs from USB and reports API level, screen and data access route |
| M1 | **Skeleton + design kit** | Rail navigation, carbon backgrounds and all gauge components run on an 800×480 emulator from `SimulatedSource` |
| M2 | **Live core screens** | Home, Engine and Race HUD show real data from the "read today" channels in the car |
| M3 | **Data Explorer** | Records a drive to USB, highlights changing bytes, and "Make gauge" saves a working mapping |
| M4 | **Chassis, Vehicle, Timer** | Built from the channels M3 confirmed. Each gauge whose channel isn't found falls back to a calculated value or hides. |
| M5 | **Polish + beta** | Settings, themes, needle sweep, night dimming, packaged `.epk`, a short install guide, testers on Q50 and Q60 |

## Testing

- **Emulator:** an AVD at 800×480 matching the probe's density, running `SimulatedSource`.
- **Replay:** recordings from Data Explorer play back through `ReplaySource`, so screens can be tested at a desk with real data.
- **Unit tests:** signal decoding (endianness, signed values, scale and offset), smoothing, peak hold, and timer start/stop logic.
- **In-car checklist:** cold start, warm-up, ignition cycle, app switch, USB pulled out during a recording.

## Rules for the project

- No Infiniti or Nissan logos or trademarks in the app UI. Original artwork only.
- Nothing taken from other App Garage apps (code, images or layouts).
- Recorded CAN logs can contain the VIN. Strip it before sharing logs publicly.
