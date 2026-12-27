<img src="docs/logo.png" width="110" alt="Hybrid Coach's logo">

# Hybrid Coach

**A live gas and electric gauge that floats on top of everything: CarPlay, the radio, the car's own map.**

Your Elantra Hybrid switches between gas and electric all day long, and the dash barely tells you why. This does. It shows what's moving the car right now, what makes the engine start, and what every drive really cost you.

And you don't have to open an app to see it. It sits on whatever screen you're already using.

It's free, it installs through [NEMESIS](https://github.com/xwtk/hmg_nemesis), and it looks like it belongs there.

![The gauge over CarPlay, the radio and the car's map](docs/1-overlay.png)

## It stays when the screen changes

![The gauge stays while the screens change](docs/2-overlay-moving.gif)

- **Pick where it shows:** every screen, only CarPlay, or not at all
- **Eight shapes and four sizes,** from a full ring to a thin strip
- **Drag it anywhere,** or lock it so your taps go straight through to what's underneath
- **It matches your theme,** and hides for the reverse camera

![All eight shapes](docs/6-shapes.png)

## Why you'll keep it

![Live on the car's screen](docs/3-hero.png)

**You find out why the engine started.** Accelerating, holding speed, heat or a low battery: it counts every one. A mark on the dial shows where your engine usually kicks in, so staying electric turns into a game.

![Why the engine came on](docs/5-engine.png)

**It looks good doing it.** Twelve themes, each with its own animation when it changes. Four go with the car's own cluster and can follow your drive mode (the car reports Eco and Smart as the same mode, so those two count as one). Or pick two colours and build one nobody else has.

![Themes changing](docs/8-themes-moving.gif)

![All twelve themes](docs/4-themes.png)

**Every drive counts.** A score, the gas in dollars, how far you went without the engine, best runs, records and monthly totals.

![Drives and history](docs/7-drives.png)

## And also

- About 50 things to put on the gauges and cards, and four layouts
- Ambient lights that follow gas, electric and braking (optional)
- A soft tick before the engine starts, and a summary when you park (optional)
- Three presets, to swap your whole setup with one tap
- Kilometres or miles, L/100 km or mpg

## Will it work in my car?

| Car | |
|---|---|
| Elantra Hybrid 2025, Canada, Gen5W screen | Made for and tested on this one |
| Other Elantra Hybrids with a Gen5W screen | Should work, not tested yet. Tell me how it goes |
| Any other car | Not supported |

You need NEMESIS on your car. Android Auto support is built in but hasn't been tried in a real car yet.

## Install

1. Download `hybrid.coach-USB.zip` from [Releases](../../releases).
2. Unzip it onto a FAT32 USB stick, so `NEMESIS.data` is at the top.
3. With the car on and in Park, plug it in and confirm.
4. Open **Hybrid Coach** and drive.

To show the gauge at low speed too, shift into reverse once with your foot on the brake. The app checks that your car reports reverse before it trusts it.

## Is it safe for my car?

- **It only reads,** with one exception: the ambient lights, if you turn them on. Your own light settings come back after the drive.
- **It leaves the car's own software alone.** Nothing is written to `/system`, and there's no LivePatch. A small recorder runs as root, because the car's services don't answer normal apps.
- **Nothing leaves your car.** The app has no internet access. "Compare the same trips" keeps where a drive starts and ends, only on the head unit, and it's off until you turn it on.
- **It uninstalls like any other package,** from NEMESIS Manager. That deletes your drives and settings too, so save them to USB first if you want to keep them. Updates keep them.
- It's a hobby project, not made or approved by Hyundai. You install it at your own risk. Set it up while parked.

## How exact is it?

Speed, distance and gas come from the car itself. Between the car's own gas updates, and for anything marked "about", it's a careful estimate. It gets better as it learns your driving.

## Something doesn't work?

Open an [issue](../../issues) and say which car and software version you have. A photo of the screen helps.

## Build

You need JDK 17, the Android SDK (platform 30, `aapt`, `zipalign`) and [D8](https://developer.android.com/tools/d8).

```sh
ANDROID_JAR=/path/to/android-30/android.jar D8_JAR=/path/to/d8.jar ./build.sh
```

Without `KEYSTORE`, `KEY_ALIAS` and `KEY_PASS` it signs with a throwaway key.

## Thanks

[xwtk](https://github.com/xwtk) for NEMESIS, and [Light Studio](https://github.com/DeFlight/gen5w-light-studio) by DeFlight for working out the ambient lights.

*Pictures show the real app with example drives. The CarPlay, radio and map screens behind the gauge are drawings.*

Built by [billyblur](https://github.com/billyblur) with Claude. [MIT licence](LICENSE)
