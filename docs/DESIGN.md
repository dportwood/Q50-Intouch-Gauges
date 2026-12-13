# Design

Carbon-fibre backgrounds with Apple-style widgets on top. The app should look at home under CarPlay on the upper screen.

## Screen

- 800 × 480 (assumed, to be confirmed on the car)
- Left navigation rail, 76 px wide, with 48 px icon buttons: Home, Engine, Race HUD, Chassis, Vehicle, Timer, Data Explorer, then Settings at the bottom
- Content area 16 px padding, 12 px gaps between cards

## Colour

| Token | Value | Use |
|---|---|---|
| `bg.twill` | `#111` with a 20 px twill tile | Default background |
| `card` | `rgba(22,22,25,0.74)`, 1 px `rgba(255,255,255,0.08)` border, 20 px blur | Every widget |
| `text.primary` | `#FFFFFF` | Values |
| `text.secondary` | `#98989F` | Labels, units (passes 4.5:1 on cards) |
| `accent` | `#FF453A` (user choice) | Boost, gear, selected states, buttons |
| `oil` | `#FF9F0A` | Oil temperature |
| `coolant` | `#64D2FF` | Coolant, intake air |
| `ok` | `#30D158` | Healthy status, shift lights low band |
| `warn` | `#FF9F0A` | Alerts, shift lights high band, changed bytes |
| `caution` | `#FFD60A` | Shift lights mid band, "testing" mappings |
| `redline` | `#FF453A` | Redline arcs |

The accent choices are red, orange, blue, purple and white.

## Type

- **Inter**, weights 300–800, tabular figures everywhere a number changes
- Labels: 11 px, semibold, uppercase, +0.07 em tracking
- Card values: 28–56 px bold. Race HUD gear: 210 px extra-bold. Timer: 112 px light.
- Data Explorer hex: JetBrains Mono 12 px

## Components

| Component | Spec |
|---|---|
| **Ring gauge** | 270° arc from 135°, round caps, 10–14 px stroke, 10% white track. Optional 3 px redline arc outside the track. Value centred, unit below. |
| **Bar** | 6–10 px tall, fully rounded, 10% white track |
| **Sparkline** | 2 px line, last 10 s, no axes |
| **Friction circle** | Rings at 0.5, 1.0 and 1.5 g. A 1.5 s fading trail. 11 px dot with a white outline. |
| **Shift lights** | 15 pill segments: 6 green, 3 yellow, 1 orange, then red to the redline. All flash at the shift point. |
| **Pill** | 12 px semibold on a 15–18% tint of its colour |
| **Segmented control** | 3 px inset, selected segment 18% white |
| **List row** | 50 px tall, 30 px rounded-square icon tile, value right-aligned |
| **Toggle** | 46 × 28, accent fill when on |

## Backgrounds

| Name | How it's drawn |
|---|---|
| Carbon twill | 20 px tile of offset diagonal gradients (2×2 twill), plus a soft top-left sheen and a bottom vignette |
| Forged carbon | Fractal-noise texture thresholded into flakes on `#0c0c0d` |
| Brushed graphite | 1 px vertical hairlines over a dark vertical gradient |
| Pure black | `#000`, for night driving |

## Motion

- Values ease on a critically damped spring (no overshoot), about 120 ms to settle
- Needles and rings sweep to full scale and back once when the app opens (can be turned off)
- No animation on labels or layout while driving
