#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Runs when the settings page opens: what the service found out, from memory, for the rows that begin with Detected.
[ -f /dev/yaalm/page ] && cat /dev/yaalm/page
exit 0
