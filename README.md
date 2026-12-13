# Q50 InTouch Gauges

A gauge app for the lower InTouch screen in 2014–2019 Infiniti Q50 and Q60. It has a carbon-fibre look, with clean, Apple-style widgets that match CarPlay on the upper screen.

> **Status: planning.** This repo holds the design mockups and the build plan. No app code yet.

![Home dashboard](mockups/screenshots/1-home.jpg)

## Screens

| | |
|---|---|
| ![Engine](mockups/screenshots/2-engine.jpg) **Engine:** boost, oil and coolant rings with redline arcs and min/max, plus intake air, oil pressure, battery and transmission sparklines | ![Race HUD](mockups/screenshots/3-race-hud.jpg) **Race HUD:** shift lights, a huge gear number, speed and RPM |
| ![Chassis](mockups/screenshots/4-chassis.jpg) **Chassis:** G-force circle, steering angle, brake/throttle/yaw, wheel speeds with slip | ![Vehicle](mockups/screenshots/5-vehicle.jpg) **Vehicle:** tire pressures, battery, oil change, doors, lights, drive mode |
| ![Timer](mockups/screenshots/6-timer.jpg) **Timer:** 0–60, 60–130, ¼ mile and lap, with a speed curve and run history | ![Data Explorer](mockups/screenshots/7-explorer.jpg) **Data Explorer:** every CAN message the head unit sees, which bytes change, and turning them into gauges |
| ![Settings](mockups/screenshots/8-settings.jpg) **Settings:** carbon twill, forged carbon, brushed graphite or black backgrounds, plus an accent colour | |

All readings in the mockups are sample values.

Open [`mockups/index.html`](mockups/index.html) in a browser to click through the screens. The CAN data map is at [`mockups/can-data-map.html`](mockups/can-data-map.html).

## Docs

- [Build plan](docs/PLAN.md): platform unknowns, architecture, milestones
- [CAN data](docs/CAN-DATA.md): which channels we can read today, which we expect to find, and how to confirm them
- [Design](docs/DESIGN.md): colours, type, components and backgrounds

## Not affiliated

This is an independent hobby project. It is not affiliated with or endorsed by Infiniti, Nissan, or the makers of other App Garage apps.
