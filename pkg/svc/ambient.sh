#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# NEMESIS starts this early while the head unit starts. Nothing is touched until Android is up.
D=${0%/svc/*}
while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done
export CLASSPATH=$D/bin/ambient.jar
exec /system/bin/app_process /system/bin gen5w.ambient.Main run
