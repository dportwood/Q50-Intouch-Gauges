# Car data

## How data reaches the app

```
Engine ECU ─┐
ABS / VDC ──┤
TCU · TPMS ─┼──► CAN gateway ──► InTouch (Linux) ──► Android 2.3 guest ──► SensorManager ──► app
Body module ┘
```

The head unit turns the CAN messages it receives into standard Android sensors: names `VS_ID_*`, vendor **Ygomi**, types **12–50**. An app reads them with `SensorManager.getSensorList(TYPE_ALL)` and `registerListener`. The value is in `values[0]`. The permission `com.ygomi.permission.IVI_CAN_READ` is granted at install on Android 2.3. Nothing is ever sent to the car.

Raw CAN frames aren't available to apps, so **Data Explorer lists these sensors**, not CAN IDs.

## The signals

Measured by the community on a 2018 Q60 Red Sport (VR30DDTT, [bugjosh/appgarage-dash](https://github.com/bugjosh/appgarage-dash)) and a Q50 3.5 Hybrid (VQ35HR, [czpeanut/q50-app](https://github.com/czpeanut/q50-app)). **Verify against your own gauges.** Meanings and scalings differ between engines.

| Type | Signal | Raw unit / scaling | Used on |
|---|---|---|---|
| 12 | Effective torque | Nm on VR30. Signed motor torque on the hybrid. | Home, Engine |
| 13 | Engine RPM | rpm (reads 0 on the hybrid) | Home, Engine, HUD |
| 14 | Coolant temperature | °C | Home, Engine, HUD |
| 15 | Oil temperature | °C | Home, Engine, HUD |
| 16 | Oil pressure | MPa on VR30 (× 145 = psi); hidden when negative | Engine |
| 17 | Vehicle speed | km/h | everywhere, Timer |
| 18 | Distance to empty | km | Home, Vehicle |
| 19, 29–31 | Fuel consumption (fine, history, average, moment) | unscaled | Data Explorer |
| 20 | Lateral acceleration | g | Chassis |
| 21 | Longitudinal acceleration | g | Chassis |
| 22 | Gear position | P=1 R=2 N=3 D=4, M1–M7 = 16–22 | Home, HUD, Vehicle |
| 23 | Accelerator pedal | % | Home, Engine, HUD, Chassis |
| 24 | Brake pedal | 0–90 | Chassis |
| 25 | Steering angle | degrees, right positive, about ±390 at full lock | Chassis |
| 27 | Illumination (day/night) | enum | Vehicle, night dimming |
| 32 | Engine power | rpm × Nm (× 1.047e-4 = kW) | Home, Engine, HUD |
| 34, 35 | Flat / low tire flags | bit fields | Data Explorer |
| 36–39 | Tire pressure FR, FL, RR, RL | psi, 0.25 steps | Vehicle |
| 41, 42 | Tire pressure setting front / rear | enum | Data Explorer |
| 43 | Odometer | km | Home, Vehicle |
| 44 | Fuel low | 0/1 | Home, Vehicle |
| 45 | Parking brake | 0/1 | Home, Vehicle |
| 50 | Door switches | bit field, 0 = all closed (VQ37 Q50) | Vehicle |
| 51 | Flash indicator (turn signals) | 0 = off, max 7 (VQ37 Q50) | Vehicle |
| 26, 28, 33, 40, 46–49, 52 | Regeneration, eco mode, display style, TPMS status, market, IOP_ILL and others | mostly flags | Data Explorer |

## Measured on a VQ37 Q50

Q50 Probe on this project's car (Android 2.3.7.0913, build 20141111, 800 × 480 at 240 dpi, 64 MB heap):

- **41 sensors, types 12–52; 38 sending** at idle in Park. Types 50 (`DOOR_SW`) and 51 (`FLASH_INDICATOR`) exist here but weren't on the cars measured before.
- **Power is rpm × torque:** at 890.6 rpm and 19 Nm, type 32 read 16,921.9 (890.6 × 19 = 16,921). The HP/torque meter uses this directly.
- **Oil pressure reads −0.098:** no sender, as expected for the VQ37VHR. The Engine screen shows torque instead.
- **Tire pressures read 0** while parked, with the low-tire flags at 15. The tire sensors sleep until the car moves, so the app treats 0 as "no reading yet" rather than four flat tires.
- **Illumination (27), regeneration (26) and eco mode (28) send nothing.**
- **Every signal arrived at 1 Hz** when the probe requested 10 Hz. Probe 1.3 requests the fastest rate to find the real ceiling. The gauges app requests "game" rate for fast signals, and Data Explorer shows what it actually gets.
- **No Bluetooth** for apps (feature no, adapter none), so an OBD adapter can't be used, and ethanol content can't reach this head unit any other way.
- The install worked: App Garage accepted our `.epk` and granted `IVI_CAN_READ`.

- **Odometer and range are in km**, even on a US car: odometer 179,156.94 km matches the car's 111k miles (111,322 mi), and range 399.4 km is about 248 mi.
- **An EcuTek Bluetooth dongle on the OBD port doesn't help.** The head unit has no Bluetooth for apps, and the dongle doesn't add to the signals the head unit receives.

## Not available

The head unit doesn't expose these as sensors: **manifold pressure, intake air temperature, battery voltage, transmission fluid temperature, wheel speeds, yaw rate, AFR, ignition timing, knock, fault codes, and ethanol content.** The app has no boost gauges; its main Home gauge is horsepower and torque.

**Ethanol content:** flex-fuel kits feed the sensor's 0–5 V signal into an ECU input (often the evap purge channel) for the tune to use. The ECU never sends that reading to the head unit, so no head-unit app can display it. The only possible route would be a Bluetooth OBD adapter reading it from the ECU, if your tune exposes it and if apps can use Bluetooth. **Q50 Probe** shows the second part on its System page.

**HP and torque:** type 12 (torque) and type 32 (power = rpm × Nm) come from the engine computer's own torque estimate, not a dyno measurement. When a car sends only one, the app calculates the other: power (kW) = torque (Nm) × rpm × 1.047e-4, which is hp = lb-ft × rpm ÷ 5252.

**Wheel slip and AWD:** there are no wheel-speed, AWD torque-split or traction-control signals. The app estimates slip from speed against the G-sensor, and from rpm against speed in manual gears 3–7 (see the README). Signals 46–50 are unnamed on other cars; if one changes during a hard launch on yours, it may be traction related.

**Oil pressure:** the VQ37VHR has an oil pressure switch, not a sender, so type 16 is expected to be missing or meaningless. The Engine screen then shows torque in its place.

If one of the unnamed or flag signals turns out to track something useful on your car, open **Data Explorer**, pick it, choose a scale and tap **Show on Home**.

## Getting results out of the car

Apps can write only to their own private folder, and the USB stick is read-only to apps. **The screen is the only way data leaves the car**, so Q50 Probe and Data Explorer are laid out to be photographed.
