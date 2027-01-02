#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Runs when the settings page opens: what the service found out, from memory, for the Status page and the range.
: > /dev/yaalm/open        # the service keeps the rows up to date for a while
[ -f /dev/yaalm/page ] && cat /dev/yaalm/page
exit 0
