#!/usr/bin/env python3
"""Zip the package and the USB stick installer. usage: package.py <pkg dir> <ambient.jar> <result dir>"""
import re
import sys
import zipfile
from pathlib import Path

pkg, jar, result = map(Path, sys.argv[1:4])
STAGE = "-alpha"        # NEMESIS takes only numbers in package-version; empty for a stable release
files = {str(p.relative_to(pkg)): p.read_bytes() for p in sorted(pkg.rglob("*")) if p.is_file()}
files["bin/ambient.jar"] = jar.read_bytes()
files["LICENSE"] = (Path(__file__).parent / "LICENSE").read_bytes()
for name, data in files.items():
    if name.endswith((".sh", ".data")) and b"\r" in data:
        sys.exit(name + " has Windows line ends")


def write(path, entries):
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
        for name, data in sorted(entries.items(), key=lambda e: (e[0] != "NEMESIS.data", e[0])):
            i = zipfile.ZipInfo(name, (2026, 1, 1, 0, 0, 0))
            i.compress_type = zipfile.ZIP_DEFLATED
            i.external_attr = (0o755 if name.endswith(".sh") else 0o644) << 16
            z.writestr(i, data)


version = re.search(rb"^package-version=(\S+)", files["NEMESIS.data"], re.M).group(1).decode()
result.mkdir(parents=True, exist_ok=True)
inner = result / "simple.ambient.zip"
write(inner, files)
out = result / ("gen5w-simple-ambient-%s%s.zip" % (version, STAGE))
write(out, {"NEMESIS.data": b"[nemesis]\nversion=1.0\ntype=install\npath=packages/simple.ambient.zip\n",
            "packages/simple.ambient.zip": inner.read_bytes()})
print(out)
