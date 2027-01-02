#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# The Show button: what the service does right now, from memory.
S=/dev/yaalm/status
[ -f /dev/yaalm/pid ] && [ -d "/proc/$(cat /dev/yaalm/pid)" ] || { echo "The service is not running. Restart the head unit."; exit 1; }
[ -f $S ] || { echo "The service has not started yet."; exit 1; }
echo > /dev/yaalm/open
print -r -- "$(cat $S)"
