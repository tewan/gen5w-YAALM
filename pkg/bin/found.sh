#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Runs when the settings page opens: what the service found out, from memory, for the Status page and the range.
mkdir -p /dev/yaalm
echo > /dev/yaalm/open        # the service keeps the rows up to date for a while
if [ -f /dev/yaalm/pid ] && [ -d "/proc/$(cat /dev/yaalm/pid)" ]; then
    [ -f /dev/yaalm/page ] && cat /dev/yaalm/page
else
    echo "now_text=The service is not running. Restart the head unit, and send a log if that does not help."
fi
exit 0
