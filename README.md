<img src="pkg/icon.png" width="96" alt="">

# gen5w-Simple-Ambient

**0.1.0-alpha**, a [NEMESIS](https://github.com/xwtk/hmg_nemesis) package for the Kia EV6

Three calm modes for the ambient light. No app and no patches: one small service, set up on its page in NEMESIS Manager.

**Status: not tried in a car yet.** Its decisions are tested with simulated drives on a PC. The calls to the car come from
packages that work in EV6s, but this package has not made them there itself.

> [!WARNING]
> **Use at your own risk.** This runs as root on your car's head unit. Install it and set it up only while parked, and never
> let it distract you. The posted limit the car shows can be wrong or missing: the signs on the road count, not the light.
> It is provided as is, without any warranty. Not affiliated with Kia, Hyundai or the NEMESIS project.

## Modes

| Mode | The light |
| --- | --- |
| **Off** (as installed) | The car's own light, put back as it was |
| **Static** | One color |
| **Speed Limit** | Below, within or over a range around the posted limit |
| **Efficiency** | 3, 5 or 7 steps between a low, a middle and a high color |

### Speed Limit

- *Lower Limit* 10 at a posted 60: 50 is within range, 49 is below. *Upper Limit* 5: 65 is within range, 66 is over.
- Over shows after the *Grace Period* (5 seconds), and goes 3 seconds after you are back.
- Over for longer than *Ignore the Limit After* (1 minute, counted from when you went over), the limit is taken to be wrong:
  within range, until you have been at or under the upper limit for 3 seconds.
- Below, and back from below, only after the *Calm Time* (15 seconds). At a stop the color stays as it is.
- Without a posted limit: within range. A sign that goes out counts for 20 more seconds.
- Speeds are rounded to whole mph or km/h, whichever the car shows. This can differ from the cluster by one.

### Efficiency

- Your efficiency over the last 5 miles of this drive (2 to 30), from the car's own energy totals. The first 2 miles don't count.
- **Your Kilowatch average**: with [Kilowatch](https://github.com/zpoon/gen5w-kilowatch) installed, the average of your last
  300 miles in its drive log is the middle color, and the ends are the percentages you set. The log is only read.
  Kilowatch doesn't offer it to other apps, so an update of Kilowatch may end this. Then, or with under 19 miles logged,
  your amounts count.
- **Amounts**: three values in mi/kWh.
- One step at a time, at most every 2 minutes (1 to 15).
- The light only takes the 64 colors of the car's wheel. Colors in between are taken from there, on the shorter way round.

## Light changes and wear

Every change is a write to the car's settings, and the car may keep those in memory that wears out. Nobody has confirmed it,
or how many writes it lasts. So:

- a color the light already has isn't sent again, also after a restart. Static is one write, once
- there is no fading by software, which would be many writes. The light is reported to fade by itself with each change
- at most 30 changes at once and 30 an hour after that, whatever happens. Changes you make in the settings always show at once
- the state is kept in memory, not on the head unit's storage

## Install

1. Uninstall any other lighting package first (Ambient+, Light Vibes, Light Studio, Synesthesia). NEMESIS 1.18.0 or later is needed.
2. Unzip `gen5w-simple-ambient-0.1.0-alpha.zip` to the root of a FAT32 stick: `NEMESIS.data` and `packages/`.
3. Parked, plug it in and confirm. Then open **gen5w-Simple-Ambient** in NEMESIS Manager and pick a mode.

**Remove:** uninstall it in NEMESIS. The car's own light comes back.

## First test in the car

1. *Static*, a color far from your own. **Status** should say `The light confirms its color` after 5 seconds.
2. *Off*: your own color, and the drive mode color if you had it on.
3. *Speed Limit*, on a drive with a passenger: **Status** should show the cluster's speed and limit.
4. *Efficiency*: after 2 miles **Status** shows mi/kWh. Compare it with Kilowatch's.

If something is off, press **Report** and open an issue with the log (Manager, Logs, `ambient`).

## Build

`./build.sh` on Ubuntu 24.04; what it needs is at its top. It runs the simulated drives first.

## License and thanks

GPL-3.0-or-later ([LICENSE](LICENSE)).

- [Ambient+](https://github.com/b1asa/ambient-plus) (GPL-3.0-or-later): how the posted limit is read (`SpeedSign.java` is
  from there, shortened), the speed, and the limit on light changes as an idea.
- [Gen5W Light Studio](https://github.com/DeFlight/gen5w-light-studio) (MIT) and
  [Light Vibes](https://github.com/dibble9012/light-vibes): the calls to the light and the Kia color wheel.
- [Kilowatch](https://github.com/zpoon/gen5w-kilowatch) (AGPL-3.0): what the car's energy readings mean. None of its code is used.
- [luce](https://github.com/LocalPaperAI/luce): the finding that the light fades by itself.
