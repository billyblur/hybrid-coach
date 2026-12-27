<img src="docs/logo.png" width="110" alt="Hybrid Coach's logo">

# Hybrid Coach

**A live gas and electric gauge that floats over CarPlay, the radio and the car's own map.**

Your Elantra Hybrid switches between gas and electric all day long, and the dash barely tells you why. This does. It shows what's moving the car right now, what makes the engine start, and what every drive really cost you.

It's free and installs from a USB stick through [NEMESIS](https://github.com/xwtk/hmg_nemesis).

![The gauge over CarPlay, the radio and the car's map](docs/1-overlay.png)

## It stays when the screen changes

![The gauge stays while the screens change](docs/2-overlay-moving.gif)

- **Pick where it shows:** every screen, only CarPlay, or not at all
- **Eight shapes and four sizes,** from a full ring to a thin strip
- **Drag it anywhere,** or lock it so your taps go straight through to what's underneath
- **It matches your theme,** and hides for the reverse camera

![All eight shapes](docs/6-shapes.png)

## Your cabin lights join in

![The cabin lights change with gas and electric](docs/9-lights.png)

**Know if you're on gas or electric without looking at a screen.** The car's own ambient lights change colour as you drive, and glide from one to the next:

![The lights gliding from electric to gas to charging](docs/10-lights-moving.gif)

- **Driving:** one colour for electric, one for gas, one for slowing down
- **Drive mode:** one colour for Eco and Smart, another for Sport
- **Custom:** your own two colours, with styles like Fade, Pulse and Rainbow

It's off until you turn it on, and your own colour comes back after the drive.

## Why you'll keep it

![Live on the car's screen](docs/3-hero.png)

**You find out why the engine started.** Accelerating, holding speed, heat or a low battery: it counts every one. A mark on the dial shows where your engine usually kicks in, so staying electric turns into a game.

![Why the engine came on](docs/5-engine.png)

**It looks good doing it.** Twelve themes, each with its own animation when it changes. Four go with the car's own cluster and can follow your drive mode. Or pick two colours and build one nobody else has.

![Themes changing](docs/8-themes-moving.gif)

![All twelve themes](docs/4-themes.png)

**Every drive counts.** A score, the gas in dollars, how far you went without the engine, best runs, records and monthly totals.

![Drives and history](docs/7-drives.png)

## And also

- About 50 things to put on the gauges and cards, and four layouts
- A soft tick before the engine starts, and a summary when you park (optional)
- Three presets, to swap your whole setup with one tap
- Save all your drives to USB as a file
- Kilometres or miles, L/100 km or mpg

## Compatibility

| Car | |
|---|---|
| 2025 Elantra Hybrid, Canada | ✅ Tested. It's my own car |
| Other Elantra Hybrids with the Gen5W screen | Should work. Not confirmed yet |

Got it running on yours? Open an [issue](../../issues) with your car and year, and I'll add it to the list. It's made around how the Elantra Hybrid works, so it's only for that car.

## Install

You need [NEMESIS](https://github.com/xwtk/hmg_nemesis) on your car.

1. Download `hybrid.coach-USB.zip` from [Releases](../../releases).
2. Unzip it onto a USB stick (FAT32).
3. With the car on and in Park, plug it in and confirm.
4. Open **Hybrid Coach** and drive.

**To uninstall,** use NEMESIS Manager like for any other package. That clears your drives too, so tap **Save to USB** in History first if you want to keep them. Updates keep everything.

## Good to know

- **It reads the car, it doesn't control it.** The only thing it can change is the ambient light colour, and only if you turn that on. Your own light settings come back after the drive.
- **Your drives stay in your car.** The app has no internet access.
- **To show the gauge at low speed too,** shift into reverse once with your foot on the brake. That's how it learns when to hide for the camera.
- **The lights use the colours your car can show,** so a few look a bit different in the cabin than on the screen.
- **Eco and Smart count as one mode,** because the car reports them as the same.
- **Speed, distance and gas come from the car itself.** Anything marked "about" is an estimate that gets better as it learns your driving.
- **Android Auto** is built in, but I use CarPlay, so tell me how it goes.

## How it works

A small recorder listens to the hybrid system, speed, gear and climate through the car's own services, and the app draws it. The recorder runs with root access, because those services don't answer normal apps. It doesn't change any of the car's own files.

Want to build it yourself? See [BUILDING.md](BUILDING.md).

## Something not right?

Open an [issue](../../issues) with a photo of the screen and I'll take a look.

## Credits

- [NEMESIS](https://github.com/xwtk/hmg_nemesis) by xwtk, which makes all of this possible
- [Light Studio](https://github.com/DeFlight/gen5w-light-studio) by DeFlight, for working out the ambient lights

Built by [billyblur](https://github.com/billyblur) with Claude.

*Pictures show the real app with example drives. The CarPlay, radio and map screens behind the gauge are drawings, and so is the cabin, which comes from the app.*

## Disclaimer

Hybrid Coach is a personal project and isn't affiliated with Hyundai or Apple. Changing your car's head unit is at your own risk. Set things up while parked.

[MIT licence](LICENSE)
