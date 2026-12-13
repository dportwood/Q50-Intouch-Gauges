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
| 26, 28, 33, 40, 46–50 | Regeneration, eco mode, display style, TPMS status, market and others | mostly flags | Data Explorer |

## Not available

The head unit doesn't expose these as sensors: **boost / manifold pressure, intake air temperature, battery voltage, transmission fluid temperature, wheel speeds, yaw rate, AFR, ignition timing, knock and fault codes.** That's why the app's big Home gauge is engine power instead of boost, as in the first mockups.

If one of the unnamed or flag signals turns out to track something useful on your car, open **Data Explorer**, pick it, choose a scale and tap **Show on Home**.

## Getting results out of the car

Apps can write only to their own private folder, and the USB stick is read-only to apps. **The screen is the only way data leaves the car**, so Q50 Probe and Data Explorer are laid out to be photographed.
