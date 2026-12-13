# CAN data

## How data reaches the screen

```
Engine ECU ─┐
ABS / VDC ──┤
TCU · TPMS ─┼──► CAN gateway ──► InTouch lower screen (App Garage app)
Body module ┘
```

The head unit only sees the messages the gateway forwards to it. A channel being on the car's CAN bus doesn't mean the head unit receives it. The Data Explorer screen exists to find out what it does receive.

## Channels by confidence

### Read today

Other App Garage apps already show these, so they reach the head unit.

| Channel | Used on |
|---|---|
| Vehicle speed | Home, Race HUD, Timer |
| Engine RPM | Home, Race HUD |
| Gear | Home, Race HUD |
| Boost | Home, Engine, Race HUD |
| Oil temperature | Home, Engine, Race HUD |
| Oil pressure | Engine |
| Coolant temperature | Home, Engine, Race HUD |
| Throttle / accelerator pedal | Home, Race HUD, Chassis |
| Fuel flow | Home (trip mpg) |
| Tire pressure ×4 | Vehicle |
| Brake lights, turn signals | Timer (staging) |
| Power and torque | Optional page |

### Likely on the bus: confirm with Data Explorer

Other modules broadcast these all the time on most modern Nissan/Infiniti platforms.

| Channel | Used on | If it's missing |
|---|---|---|
| Steering angle and rate | Chassis | Hide the card |
| Wheel speeds ×4 | Chassis (slip), Timer | Use vehicle speed |
| Yaw rate | Chassis | Calculate from steering + speed |
| Lateral and longitudinal G | Chassis | Calculate longitudinal G from speed change and lateral G from yaw × speed |
| Brake pressure | Chassis | Show brake on/off from the brake light |
| Intake air temperature | Home, Engine | Hide |
| Battery voltage | Engine, Vehicle | Hide |
| Fuel level | Home (range) | Hide range |
| Outside air temperature | Vehicle, Timer (run conditions) | Hide |
| Odometer and trip | Vehicle | Hide |
| Drive mode (Standard, Sport, Sport+, Snow, Eco, Personal) | Home, Vehicle | Hide the pill |
| Transmission fluid temperature | Engine | Hide |
| Cruise set speed | Race HUD | Hide |
| Doors, hood, trunk, seatbelts, headlights, reverse, parking brake | Vehicle | Hide each row |
| Climate settings | Not used yet | n/a |

### Needs OBD-II requests

The engine computer only answers these when asked. The head unit may not be allowed to send requests.

Air-fuel ratio · ignition timing · knock retard · fuel trims · mass airflow · boost target · catalyst temperature · fault codes

### Calculated in the app

No extra access needed:

0–60 and 60–130 times · ¼-mile time and trap speed · lap and sector times · peak, min and max · wheel slip · instant and trip mpg · shift-point advice · estimated wheel horsepower · G from speed change

## How to confirm a channel

1. Open **Data Explorer** and start a recording.
2. Do one thing at a time and watch which bytes light up:
   - turn the wheel lock to lock while parked → steering angle
   - press the brake hard while stopped → brake pressure
   - switch drive modes → drive mode
   - open and close each door → body status
   - let the car warm up → slow-rising temperatures
3. Tap the ID, choose the bytes, set the type (unsigned or signed, 8 or 16 bit, byte order), scale and offset until the value makes sense, then tap **Make gauge**.
4. Export the mapping to USB and open a pull request adding it to `assets/signals/`.

A CAN adapter on the OBD port shows the whole bus. That's useful for comparison, but it doesn't show what the head unit itself receives.
