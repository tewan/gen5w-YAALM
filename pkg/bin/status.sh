#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# The Show button: what the service does right now, from memory.
S=/dev/yaalm/status
[ -f $S ] || { echo "The service has not started yet."; exit 1; }
: > /dev/yaalm/open
print -r -- "$(cat $S)"
