#!/usr/bin/env python3
"""Writes the [setting.N] sections of pkg/NEMESIS.data, below its line "# settings". Run it after a change here."""
from pathlib import Path

COLORS = "|".join("%s:%s" % c for c in (
    ("#fe0145", "Red"), ("#ff4423", "Red Orange"), ("#ff6930", "Orange"), ("#ffa646", "Light Orange"), ("#ffc358", "Amber"),
    ("#ffcd76", "Pale Yellow"), ("#ffe8c8", "Warm White"), ("#ffffff", "White"), ("#e9ffdd", "Mint White"), ("#a6e25b", "Lime"),
    ("#84e562", "Light Green"), ("#51e176", "Green"), ("#3eee98", "Spring Green"), ("#2cfabd", "Aqua Green"), ("#19faed", "Turquoise"),
    ("#10e6fc", "Cyan"), ("#10bbfc", "Sky Blue"), ("#10a3fc", "Light Blue"), ("#106ffc", "Blue"), ("#1043f4", "Deep Blue"),
    ("#211cef", "Indigo"), ("#521cef", "Blue Violet"), ("#881def", "Violet"), ("#b723ea", "Purple"), ("#d51bc0", "Magenta"),
    ("#eb0e99", "Pink"), ("#f60660", "Rose")))
out = []


def add(type_, title=None, key=None, show=None, **more):
    out.append("[setting.%d]" % sum(l.startswith("[") for l in out))
    for k, v in dict(key=key, type=type_, title=title, **more, **{"show-if": show}).items():
        if v is not None:
            out.append("%s=%s" % (k, v))
    out.append("")


def color(title, key, default, show, summary=None):
    add("color", title, key, show, summary=summary, choices=COLORS, default=default)


def slider(title, key, lo, hi, default, unit, show, summary=None, step=1):
    add("slider", title, key, show, summary=summary, min=lo, max=hi, step=step, unit=unit, default=default)


LATER = "Filled in a moment after this page is opened."
ON, S, E, MPH = "mode!=off", "mode=speed", "mode=efficiency", "mph or km/h"
add("choice", "Mode", "mode", choices="off:Off|static:Color|speed:Speed Limit|efficiency:Efficiency", default="off",
    summary="Off gives the car its own light back. Advanced can change the mode with the drive mode.")
add("choice", "Units", "units", ON, choices="car:Same as the car|mi:Miles|km:Metric", default="car")
C = "mode=static"
add("choice", "Color", "static_kind", C, choices="one:One color|start:Random on start|day:Color of the day|timer:Random on a timer", default="one",
    summary="Random on start is a new one each time the car is switched on. The color of the day stays for every drive of it.")
color("Pick a Color", "static_color", "#10a3fc", "static_kind=one")
add("choice", "New Color Every", "static_every", "static_kind=timer", default=15,
    summary="With Flash on the Hour, it goes by the clock, and a change on the hour comes with the flash.",
    choices="1:1 minute|5:5 minutes|10:10 minutes|15:15 minutes|30:30 minutes|60:1 hour|120:2 hours")
add("choice", "Pick From", "static_from", "static_kind!=one", default="vivid",
    choices="vivid:Vivid, all but the whites|all:All 27|reds:Reds: Red Orange, Red, Rose, Pink, Magenta"
            "|greens:Greens: Lime, Light Green, Green, Spring Green, Aqua Green|blues:Blues: Cyan, Sky Blue, Light Blue, Blue, Deep Blue, Indigo"
            "|primaries:Primaries: Red, Green, Deep Blue|whites:Whites: Warm White, White, Mint White|own:My own, set them below")
add("checkbox", "Flash on the Hour", "static_hour", C, default=0, summary="Twice, by the clock of the head unit. Uses 4 light changes.")
add("hidden", key="start_text")

add("heading", "Colors", show=S)
color("Below Range", "speed_color_low", "#10a3fc", S)
color("Within Range", "speed_color_within", "#ffffff", S)
color("Over the Limit", "speed_color_over", "#fe0145", S)
add("checkbox", "No Posted Limit: Same as Within Range", "speed_none_same", S, default=1)
color("No Posted Limit", "speed_color_none", "#881def", "speed_none_same=0")
add("heading", "Limits", show=S)
slider("Lower Limit", "speed_under", 0, 40, 10, MPH, S, "More than this much below the posted limit is below range.")
add("checkbox", "Upper Limit: Match the Car's Offset", "speed_over_match", S, default=0,
    summary="The Highway Driving Assist offset set in the car is the upper limit. Until it is known, your own counts.")
slider("Upper Limit", "speed_over", 0, 40, 5, MPH, "speed_over_match=0", "More than this much above the posted limit is over.")
add("info", "Range", "speed_text", S, summary="Filled in a moment after a change.")
add("choice", "Flash on Change", "speed_flash", S, choices="off:Off|lower:When Lower|always:Always", default="off",
    summary="When the posted limit changes, the light goes off and on twice, in 4 seconds. Each time is 4 more light changes, and possibly more wear.")
add("heading", "Delays", show=S)
slider("Grace Period", "speed_grace", 0, 15, 5, "seconds", S, "How long you can be over before the color changes.")
add("choice", "Ignore the Limit After", "speed_giveup", S, choices="30:30 seconds|60:1 minute|120:2 minutes|300:5 minutes|never:Never", default=60,
    summary="Over for this long, the posted limit is taken to be wrong: within range, until you slow down to the upper limit.")

add("heading", "Colors", show=E)
color("Inefficient", "eff_color_low", "#fe0145", E)
color("Average", "eff_color_mid", "#ffc358", E)
color("Efficient", "eff_color_high", "#51e176", E)
add("choice", "Color Steps", "eff_steps", E, choices="3:3, your colors|5:5, one in between|7:7, two in between", default=5,
    summary="More steps mean more light changes, and possibly more wear.")
add("heading", "Efficiency Levels", show=E)
add("checkbox", "Use Kilowatch Average", "eff_kilowatch", E, default=0, summary="The average of all drives in Kilowatch's log.")
add("hidden", key="view")
add("number", "Your Average Efficiency", "eff_average", "view=mi", min="1.0", max="8.0", step="0.1", unit="mi/kWh", default="3.8")
add("number", "Your Average Efficiency", "eff_average_km", "view=km", min="7.0", max="60.0", step="0.1", unit="kWh/100 km", default="16.4")
add("choice", "Follow", "eff_follow", E, choices="drive:This Drive|recharge:Since Recharge", default="drive",
    summary="Since Recharge is the average the car keeps itself. This Drive starts when the car is switched on.")
add("info", "Levels", "eff_text", E, summary="Filled in a moment after a change.")
slider("Inefficient", "eff_worse", 5, 20, 10, "%", E, "This much worse than the average.")
slider("Efficient", "eff_better", 5, 20, 10, "%", E, "This much better than the average.")

add("heading", "Brightness", show=ON)
add("checkbox", "Set Brightness", "bright_set", ON, default=0, summary="Off keeps the brightness set in the car.")
slider("Brightness", "bright", 1, 10, 7, None, "bright_set=1")
add("checkbox", "Dimmed in Dark", "bright_dim", "bright_set=1", default=1, summary="Lets the car dim the light when it is dark outside.")

add("heading", "More")
add("multi", "My Own Colors", "static_own", "static_from=own", choices=COLORS, default="#fe0145,#ffc358,#51e176,#10a3fc,#881def", summary="For Pick From: My own. With none ticked, Vivid counts.")
add("page", "Status", "status", summary="What was detected, and what the light follows.")
for title, key in (("Right Now", "now_text"), ("Drive Mode", "drive_text"), ("Posted Limit", "limit_text"), ("Speed Limit Offset", "offset_text"),
                   ("Efficiency", "trip_text"), ("Kilowatch Average", "kilowatch_text"), ("Car Brand", "brand_text"), ("Units in the Car", "units_text")):
    add("info", title, key, page="status", summary=LATER)
add("button", "Check Again", "show", page="status", summary="The rows here follow the car for 3 minutes. This starts them again.", button="Show", run="bin/status.sh")
add("page", "Advanced", "advanced", summary="Light change limit, fine tuning and diagnostics.")
add("choice", "Light Change Limit", "changes", page="advanced", default="default",
    choices="safe:Safe, 75 an hour|default:Default, 150 an hour|generous:Generous, 300 an hour|always:Always, up to 2 a second",
    summary="The car may store every change in memory that wears out. Not confirmed, but the damage would be permanent. A flash is 4 changes, so with Flash on Change, Safe can run out quickly.")
add("choice", "Speed Limit Offset Set in the Car", "speed_offset", S, page="advanced", choices="auto:Automatic|0:0|5:5 over|10:10 over", default="auto",
    summary="The car adds it to the limit it passes on, so it is taken off again. Automatic finds it where no limit is posted, such as when parked.")
add("slider", "Response Time", "speed_response", S, page="advanced", min=1, max=10, step=1, unit="seconds", default=1,
    summary="Before every color change but the one for over the limit, which has the Grace Period.")
add("choice", "Car Brand", "brand", page="advanced", choices="auto:Automatic|kia:Kia|hyundai:Hyundai|genesis:Genesis (not tested)", default="auto",
    summary="Kia and Hyundai lights take different colors. What a Genesis takes is not known: it gets Hyundai's. Pick another if the color does not change.")
add("checkbox", "Change by Drive Mode", "drive_on", page="advanced", default=0,
    summary="Each drive mode uses the mode picked here. The Mode on the main page shows whose settings you see. N, Custom and other drive modes, such as GT, get a row once the car has been in them.")
for name, key, default in (("Eco", "drive_eco", "efficiency"), ("Normal", "drive_normal", "speed"), ("Sport", "drive_sport", "speed"), ("Snow", "drive_snow", "efficiency")):
    add("choice", name, key, "drive_on=1", page="advanced", default=default, choices="efficiency:Efficiency|speed:Speed Limit|static:Color|off:Off")
add("hidden", key="drive_had")
for bit, name, key in ((1, "N", "drive_n"), (2, "Custom", "drive_custom"), (4, "Other, such as GT", "drive_other")):
    add("choice", name, key, "drive_had=" + "|".join(str(i) for i in range(8) if i & bit), page="advanced", default="speed", choices="efficiency:Efficiency|speed:Speed Limit|static:Color|off:Off")
add("button", "Save Diagnostic Data", "report", page="advanced", summary="Writes the settings and the car's readings to this package's log.", button="Write to Log", run="bin/report.sh")

p = Path(__file__).parent / "pkg/NEMESIS.data"
p.write_text(p.read_text().split("# settings\n")[0] + "# settings\n" + "\n".join(out))
