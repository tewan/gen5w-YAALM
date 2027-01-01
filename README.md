<img src="pkg/icon.png" width="96" alt="">

# gen5w-YAALM

**0.10.2, a test version**, a [NEMESIS](https://github.com/xwtk/hmg_nemesis) package for the Kia EV6, and now to be tried on Hyundais

Yet Another Ambient Light Mod. Three calm modes for the ambient light. No app and no patches: one small
service, set up on its page in NEMESIS Manager.

**Status: test version.** 0.8.0 works in the one car it has been driven in, a 2022 US EV6. The Hyundai colors and the lower light
of the Ioniq 6, and *Change by Drive Mode*, are new here and **have not been tried in any car**, only with a pretend one on a PC. For an EV6, take the release.

> [!WARNING]
> **Use at your own risk.** This runs as root on your car's head unit. Install it and set it up only while parked, and never
> let it distract you. The posted limit the car shows can be wrong or missing: the signs on the road count, not the light.
> It is provided as is, without any warranty. Not affiliated with Kia, Hyundai or the NEMESIS project.

## Which cars

This is for head units on the Android-based Gen5W software with NEMESIS, in cars whose ambient light color can be chosen.

| Car | |
| --- | --- |
| **Kia EV6**, 2022, US | Works |
| **Kia EV6**, other years and regions | Should work, not tried |
| **Kia Niro EV** (2023) | May work: other light packages use the same colors for it. Not tried |
| **Other Kias** | Not known |
| **Hyundai Ioniq 5** | To be tried, with this version |
| **Hyundai Ioniq 6** | To be tried, with this version. Both lights show the same color |
| **Other Hyundais** | Not known |
| **Genesis** | Not known. The head unit is the same kind (a G70 runs NEMESIS), but what colors its light takes is not known: it gets a Hyundai's |

- The brand is found by the car's model code. If the color doesn't change, pick it under *Advanced*, *Car Brand*. What isn't known
  as a Kia is taken for a Hyundai.
- A Hyundai's light takes other colors than a Kia's: 64 of its own and 6 presets. Each color here is shown as the one closest to it.
  Greens differ the most.
- With two lights, a change of color is two changes for the *Light Change Limit*.
- NEMESIS shows this package in yellow on a Niro EV, Ioniq 5 or Ioniq 6, as not tried there. On other cars it asks before it installs it.
- *Efficiency* is for electric cars.
- The Linux-based Gen5W_L doesn't run NEMESIS packages like this one. See [luce](https://github.com/LocalPaperAI/luce).

Tried it on another car? Please open an issue with the car, its year and region, what worked, and the log after pressing **Save
Diagnostic Data**. For a Hyundai, these help the most:

1. *Color*, one color: does the light take White, Red, Green and Light Blue? Does **Status** say `The light confirms its color`?
2. Ioniq 6: do the upper and the lower light both change?
3. *Off*: are the car's own colors back, on both lights?
4. *Speed Limit* and *Efficiency*: does **Status** show the same speed, limit and efficiency as the cluster?

## Modes

| Mode | The light |
| --- | --- |
| **Off** (as installed) | The car's own light, put back as it was |
| **Color** | One color, or one at random: at each start, for the day, or on a timer |
| **Speed Limit** | Below, within or over a range around the posted limit |
| **Efficiency** | 3, 5 or 7 steps between a low, a middle and a high color |

**Brightness** can be set for all modes, 1 to 10, with *Dimmed in Dark* left to the car. Otherwise the car's own stays.
**Units** are those the car shows, or miles or metric.

### Change by Drive Mode

On the *Advanced* page, off as installed. Each drive mode then has a mode of its own: Eco and Snow *Efficiency*, Normal and Sport
*Speed Limit*, until you pick others.

- *N*, *Custom* and *Other, such as GT* get a row of their own once the car has been in such a mode, and are *Speed Limit* until you
  pick something else. Cars without them never show them. None of these has been tried: **if you have one, please send a log**
  (*Write to Log* in that mode).
- It goes by what the car's own settings app announces when the drive mode changes. Until the first change after a start, the mode
  may not be known, and then the *Mode* on the main page counts. *Detected Drive Mode* shows it.
- The *Mode* on the main page shows whose settings you see, *Off* there is off.
- A drive mode has to be kept for 2 seconds, so that going through them with the button changes nothing in between.
- With the car off, it stays as it was. A random color stays the same for the drive, also after another mode in between.
- The drive mode is only read from what the head unit has heard. Nothing is sent to the car for it.

### Color

- **Random on start**: a new one each time the car is switched on. A restart of the head unit on the road doesn't change it.
- **Color of the day**: worked out from the date, so it is the same for every drive of a day. Past midnight on the road, it changes
  at the next start.
- **Random on a timer**: every minute to every 2 hours. With *Flash on the Hour*, it goes by the clock: at the full hour, the quarter
  and so on. On the hour, the light goes dark in the old color and comes back in the new one.
- *Pick From*: a preset, or *My own*, ticked under *My Own Colors* at the bottom. The same color never comes twice in a row, and
  with more than 8 to pick from, neither does one that looks nearly the same.
- *Flash on the Hour*: twice, by the clock of the head unit, and only while the car is on.

### Speed Limit

- *Lower Limit* 10 at a posted 60: 50 is within range, 49 is below. *Upper Limit* 5: 65 is within range, 66 is over.
- *Upper Limit: Match the Car's Offset* takes the offset set in the car (below) as the upper limit. Until it is known, your own counts.
- Over shows after the *Grace Period* (5 seconds). Everything else shows after the *Response Time* (1 second).
- Over for longer than *Ignore the Limit After* (1 minute, counted from when you went over), the limit is taken to be wrong:
  within range, until you have slowed down to the upper limit.
- At a stop the color stays as it is. A sign that goes out counts for 5 more seconds.
- *No Posted Limit* has a color of its own, or is the same as within range.
- *Flash on Change*: when the posted limit changes, or only when it gets lower, the light goes off and on twice, in about four
  seconds. A color that changes meanwhile does so while the light is off. The new limit has to last the response time first. It
  doesn't flash at the first limit of a drive, nor when the same one comes back after a gap. Off as installed.
- Speeds are rounded to whole mph or km/h. This can differ from the cluster by one.

**Speed Limit Offset Set in the Car.** With an offset in the car's Driver Assistance settings, the car passes on the posted
limit with it added: 65 for a 60. It is taken off again. *Automatic* finds it: where nothing is posted, the car passes on the bare
offset, so the lowest number seen for 5 seconds is it. The car's own setting can be read too, but only as a code whose meaning
isn't known (0 with an offset of 5), so it only tells that the offset has to be found again. A higher offset is also noticed when you
drive well over what would be a posted 5. If it gets it wrong, pick 0, 5 or 10.

### Efficiency

- The average is the middle color, and the ends are your percentages from it, to the nearest tenth: 3.8 with 10 % is 3.4 and 4.2.
- *Follow: This Drive* is worked out from the car's totals of energy and its odometer, from when the car was switched on. In the
  car it has been driven in, it is mostly within 0.1 mi/kWh of the cluster, which seems to update less often. If this package
  starts in the middle of a drive, only what comes after counts. The car also has a number it calls the average of the drive. As
  it may belong to the last drive, it is taken only once it has changed twice on the road. **Status** says which of the two it is.
- *Follow: Since Recharge* is the average the car keeps itself, as on the cluster.
- Straight to the right color when you choose the mode, and from then on with the number, at most every 15 seconds.
- **Use Kilowatch Average**: with [Kilowatch](https://github.com/zpoon/gen5w-kilowatch) installed, the average of all drives in its
  log. The log is only read. Kilowatch doesn't offer it to other apps, so an update of Kilowatch may end this. Then, or with
  under 19 miles logged, your own average counts.
- The light only takes the 64 colors of the car's wheel. Colors in between are taken from there, on the shorter way round.

## Light changes and wear

Every change is a write to the car's settings, and the car may keep those in memory that wears out. Nobody has confirmed it,
or how many writes it lasts. So:

- a color the light already has isn't sent again, also after a restart. One color is one write, once
- there is no fading by software, which would be many writes. The light is reported to fade by itself with each change
- there is a limit, whatever happens: *Light Change Limit* on the *Advanced* page. Safe is 40 changes to hand and 75 an hour, Default
  75 and 150, Generous 150 and 300, and Always up to 2 a second, which is as good as none. Changes you make in the settings
  always show at once
- a flash is 4 changes. Without room for them under that limit there is none, which comes soonest with Safe
- the state is kept in memory, not on the head unit's storage

## Install

It was called gen5w-Simple-Ambient up to 0.2.0. NEMESIS takes this for another package: uninstall that one first. Its settings
are not carried over.

1. Uninstall any other lighting package first (Ambient+, Light Vibes, Light Studio, Synesthesia). NEMESIS 1.18.0 or later is needed.
2. Unzip `gen5w-yaalm-0.10.2-test.zip` to the root of a FAT32 stick: `NEMESIS.data` and `packages/`.
3. Parked, plug it in and confirm. Then open **gen5w-YAALM** in NEMESIS Manager and pick a mode.

**Remove:** uninstall it in NEMESIS. The car's own light comes back.

## To check that it works in your car

1. *Color*, one color far from your own. **Status** should say `The light confirms its color` after 5 seconds.
2. *Off*: your own color, and the drive mode color if you had it on.
3. *Speed Limit*, parked for ten seconds: **Range** should end in the offset you set in the car. Then, on a drive with a
   passenger, **Status** should show the cluster's speed and the posted limit.
4. *Efficiency*: **Status** should show about the same number as the cluster, both for *This Drive* and *Since Recharge*.
5. *Set Brightness*, then untick it: the car's own comes back.

If something is off, press **Save Diagnostic Data** on the *Advanced* page and open an issue with the log (Manager, Logs, `ambient`).

## Build

`./build.sh` on Ubuntu 24.04; what it needs is at its top. It runs the simulated drives first.
The settings page is written by `settings.py`, the icon by `icon.py`.

## License and thanks

GPL-3.0-or-later ([LICENSE](LICENSE)).

- [Ambient+](https://github.com/b1asa/ambient-plus) (GPL-3.0-or-later): how the posted limit is read (`SpeedSign.java` is
  from there, shortened), the speed, and the limit on light changes as an idea.
- [Gen5W Light Studio](https://github.com/DeFlight/gen5w-light-studio) (MIT) and
  [Light Vibes](https://github.com/dibble9012/light-vibes): the calls to the light, the lower light, and the colors of Kias and
  Hyundais.
- [Kilowatch](https://github.com/zpoon/gen5w-kilowatch) (AGPL-3.0): what the car's energy readings mean. None of its code is used.
- [ccNC](https://github.com/JacobPantuso/ccnc-gen5w) (MIT): the name of the car's offset setting.
- [gen5w-ccnc-home-theme](https://github.com/dlatnqls0815-spec/gen5w-ccnc-home-theme) and [ccNC](https://github.com/JacobPantuso/ccnc-gen5w):
  the announcement with the drive mode's name, and the car's names for it. None of their code is used.
- [egmp-aa-ev-feat](https://github.com/willemcvu/egmp-aa-ev-feat), [hu-gauges](https://github.com/nathanflippi-rgb/nemesis-hu-apps),
  [Gen5WLauncher](https://github.com/DVWburner/Gen5WLauncher) and [android-auto-overlay-palisade](https://github.com/suomi1324-maker/android-auto-overlay-palisade):
  where the drive mode can be read, and its numbers. None of their code is used.
- [luce](https://github.com/LocalPaperAI/luce): the finding that the light fades by itself.
