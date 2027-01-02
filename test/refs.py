#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""refs.py <android.jar> <folder of classes>: every call and field of Android's or Java's has to be there in Android.

The compiler on a PC goes by its own Java. It lets calls through that the head unit doesn't have, which end the service there.
One of them is wait() on something declared as a List: newer compilers look for it in List itself, where Android has none.
"""
import struct
import sys
import zipfile
from pathlib import Path


def read(b):
    """name, super, interfaces, members {name+type}, references [(class, name+type, interface call)]"""
    at, pool, n = 10, {}, struct.unpack(">H", b[8:10])[0]
    i = 1
    while i < n:
        t = b[at]
        if t == 1:
            size = struct.unpack(">H", b[at + 1:at + 3])[0]
            pool[i] = b[at + 3:at + 3 + size].decode("utf-8", "replace")
            at += 3 + size
        elif t in (5, 6):
            at += 9
            i += 1
        elif t in (7, 8, 16, 19, 20):
            pool[i] = (t, struct.unpack(">H", b[at + 1:at + 3])[0])
            at += 3
        elif t == 15:
            at += 4
        else:
            pool[i] = (t,) + struct.unpack(">HH", b[at + 1:at + 5])
            at += 5
        i += 1
    word = lambda p: struct.unpack(">H", b[p:p + 2])[0]
    cls = lambda k: pool[pool[k][1]] if k else None
    name, sup, count = cls(word(at + 2)), cls(word(at + 4)), word(at + 6)
    at += 8
    faces = [cls(word(at + 2 * k)) for k in range(count)]
    at += 2 * count
    members = set()
    for _ in range(2):
        count = word(at)
        at += 2
        for _ in range(count):
            members.add(pool[word(at + 2)] + pool[word(at + 4)])
            attributes = word(at + 6)
            at += 8
            for _ in range(attributes):
                at += 6 + struct.unpack(">I", b[at + 2:at + 6])[0]
    refs = [(cls(v[1]), pool[pool[v[2]][1]] + pool[pool[v[2]][2]], v[0] == 11) for v in pool.values() if isinstance(v, tuple) and v[0] in (9, 10, 11)]
    return name, sup, faces, members, refs


android = zipfile.ZipFile(sys.argv[1])
there, known, own = set(android.namelist()), {}, {}
for p in Path(sys.argv[2]).rglob("*.class"):
    c = read(p.read_bytes())
    own[c[0]] = c


def find(c):
    if c in own:
        return own[c]
    if c not in known:
        known[c] = read(android.read(c + ".class")) if c + ".class" in there else None
    return known[c]


def has(c, member, face):
    k = find(c)
    if k is None:
        return False
    if member in k[3]:
        return True
    return any(has(f, member, face) for f in k[2]) or bool(k[1]) and not face and has(k[1], member, face)


wrong = sorted({"%s: %s.%s" % (c[0], r[0], r[1]) for c in own.values() for r in c[4] if not r[0].startswith("[") and not has(*r)})
if wrong:
    sys.exit("not there in Android:\n  " + "\n  ".join(wrong))
print("%d classes: every call is there in Android" % len(own))
