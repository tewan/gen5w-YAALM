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
    echo "drive mode in the system log:"
    logcat -d -v time | grep -iE 'DRIVE_MODE_DATA_M_RESP: |mDriveModeImg|ccncDrive'
    echo "faults in the system log:"
    logcat -d -v time -s AndroidRuntime:E dalvikvm:E | grep -v beginning
    ls -l /data/data/com.nemesis.kilowatch/files/drives.csv
    echo "====="
} >> /data/nemesis/logs/yaalm/ambient.log 2>&1
echo "Written. See Logs, ambient."
