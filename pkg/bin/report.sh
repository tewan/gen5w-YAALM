#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# The Save Diagnostic Data button: the settings, the state and the car's raw readings into the service's log (Manager, Logs).
{
    echo "===== report $(date '+%m-%d %H:%M:%S')"
    getprop ro.build.product
    grep -v '^#' /data/nemesis/settings/yaalm
    cat /dev/yaalm/status; echo
    cat /dev/yaalm/raw; echo
    cat /dev/yaalm/drive
    cat /dev/yaalm/page
    echo "drive mode broadcasts:"
    dumpsys activity broadcasts | grep -iE -A3 -m 40 'drive_?mode'
    echo "drive mode in the system log:"
    logcat -d -v time | grep -iE -m 120 'drive_?mode|popup for mode|ccncDrive'
    ls -l /data/data/com.nemesis.kilowatch/files/drives.csv
    echo "====="
} >> /data/nemesis/logs/yaalm/ambient.log 2>&1
echo "Written. See Logs, ambient."
