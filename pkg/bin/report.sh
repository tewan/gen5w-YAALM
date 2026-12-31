#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# The Write button: the settings, the state and the car's raw readings into the service's log (Manager, Logs).
{
    echo "===== report"
    getprop ro.build.product
    grep -v '^#' /data/nemesis/settings/simple.ambient
    cat /dev/simple-ambient/status; echo
    cat /dev/simple-ambient/raw; echo
    ls -l /data/data/com.nemesis.kilowatch/files/drives.csv
    echo "====="
} >> /data/nemesis/logs/simple.ambient/ambient.log 2>&1
echo "Written. See Logs, ambient."
