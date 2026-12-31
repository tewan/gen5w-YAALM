#!/usr/bin/env python3
"""Draws pkg/icon.png: a gauge with 5 steps, the needle at the 4th, and a light bulb lit in that step's color. Gauge, needle and
bulb share one center. The colors are ones the car's light can show. Needs cairosvg."""
import math
from pathlib import Path

import cairosvg

DARK, STEPS, AT = "#141820", ("#ff6930", "#ffc358", "#51e176", "#19faed", "#10a3fc"), 3
X, Y, RING, WIDE, GAP = 256, 302, 196, 54, 2.5
FROM, EACH = 150, 240 / len(STEPS)      # degrees, clockwise from the right


def at(deg, r):
    return X + r * math.cos(math.radians(deg)), Y + r * math.sin(math.radians(deg))


def step(i):
    a = FROM + i * EACH + (GAP if i else 0)
    b = FROM + (i + 1) * EACH - (GAP if i < len(STEPS) - 1 else 0)
    return '<path d="M%.1f %.1fA%d %d 0 0 1 %.1f %.1f" stroke="%s" stroke-width="%d" fill="none"/>' % (*at(a, RING), RING, RING, *at(b, RING), STEPS[i], WIDE)


def needle(color, edge, length=192, base=18, tip=5):
    d = FROM + (AT + .5) * EACH
    (ax, ay), (bx, by), (tx, ty), q = at(d + 90, base), at(d - 90, base), at(d, length), tip / base
    points = (ax, ay), (tx + (ax - X) * q, ty + (ay - Y) * q), (tx + (bx - X) * q, ty + (by - Y) * q), (bx, by)
    return '<path d="M%sz" fill="%s" stroke="%s" stroke-width="%d" stroke-linejoin="round"/>' % ("L".join("%.1f %.1f" % p for p in points), color, color, edge)


svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
<rect width="512" height="512" rx="108" fill="{DARK}"/>
{"".join(step(i) for i in range(len(STEPS)))}
{needle(DARK, 34)}{needle("#fff", 8)}
<g transform="translate({X} {Y}) scale(.7)">
<path d="M0-106c-64 0-110 47-110 106 0 38 19 64 38 85 13 15 20 27 22 43H50c2-16 9-28 22-43C91 64 110 38 110 0 110-59 64-106 0-106z" fill="{STEPS[AT]}"/>
<path d="M16-76L-52 22h42L-24 100 50-4H6z" fill="{DARK}"/>
<path d="M-46 152H46M-32 182H32" stroke="#c3cad6" stroke-width="22" stroke-linecap="round"/>
</g></svg>'''
cairosvg.svg2png(svg.encode(), write_to=str(Path(__file__).parent / "pkg/icon.png"), output_width=192, output_height=192)
