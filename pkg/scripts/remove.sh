#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Before an uninstall and an update, with the service stopped: the car's own light comes back.
D=${0%/scripts/*}
if [ -f /data/nemesis/yaalm/saved ]; then
    export CLASSPATH=$D/bin/ambient.jar
    /system/bin/app_process /system/bin gen5w.ambient.Main restore
fi
rm -r /data/nemesis/yaalm /dev/yaalm 2>/dev/null
exit 0
