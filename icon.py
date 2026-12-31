#!/usr/bin/env python3
"""Draws pkg/icon.png: a light bulb with a bolt, in front of a gauge from red over amber to green. Needs cairosvg."""
import math
from pathlib import Path

import cairosvg

CX, CY, R, W = 256, 270, 188, 46
STOPS = ((0, (254, 1, 69)), (.5, (255, 195, 88)), (1, (81, 225, 118)))
FROM, TO = 150, 390      # degrees, clockwise from the right: a gauge open at the bottom


def at(deg, r):
    return CX + r * math.cos(math.radians(deg)), CY + r * math.sin(math.radians(deg))


def color(x):
    for (a, p), (b, q) in zip(STOPS, STOPS[1:]):
        if x <= b:
            return "rgb(%d,%d,%d)" % tuple(round(i + (j - i) * (x - a) / (b - a)) for i, j in zip(p, q))


def arc(a, b, c, cap="butt"):
    return '<path d="M%.2f %.2fA%d %d 0 0 1 %.2f %.2f" fill="none" stroke="%s" stroke-width="%d" stroke-linecap="%s"/>' % (*at(a, R), R, R, *at(b, R), c, W, cap)


n = 80
step = (TO - FROM) / n
gauge = arc(FROM, FROM + 1, color(0), "round") + arc(TO - 1, TO, color(1), "round")
gauge += "".join(arc(FROM + i * step, min(TO, FROM + (i + 1.3) * step), color((i + .5) / n)) for i in range(n))
svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512">
<rect width="512" height="512" rx="108" fill="#141820"/>
{gauge}
<path d="M256 142c-64 0-110 47-110 106 0 38 19 64 38 85 13 15 20 27 22 43h100c2-16 9-28 22-43 19-21 38-47 38-85 0-59-46-106-110-106z" fill="#fff6dc"/>
<path d="M272 172L204 270h42l-14 78 74-104h-44z" fill="#141820"/>
<rect x="206" y="390" width="100" height="22" rx="11" fill="#c3cad6"/>
<rect x="216" y="420" width="80" height="22" rx="11" fill="#c3cad6"/>
<rect x="234" y="450" width="44" height="16" rx="8" fill="#c3cad6"/>
</svg>'''
out = Path(__file__).parent / "pkg/icon.png"
cairosvg.svg2png(svg.encode(), write_to=str(out), output_width=192, output_height=192)
