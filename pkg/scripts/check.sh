#!/system/bin/sh
# SPDX-License-Identifier: GPL-3.0-or-later
# Before anything is installed: two programs must not drive one light. HMG-API's mods are in a folder of their own.
for m in ambient-plus light-vibes synesthesia gen5w-light-studio; do
    if [ -d "/data/hmgapi/mods/$m" ]; then
        echo "HMG-API has another lighting mod installed ($m). Remove it there first, then install this."
        exit 1
    fi
done
exit 0
