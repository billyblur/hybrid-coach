#!/system/bin/sh
# Puts the owner's own ambient light colour back, if Hybrid Coach was showing another.
D=${0%/*}/..
[ -f /data/nemesis/hybridcoach/light ] || exit 0
CLASSPATH=$D/bin/coach.jar
export CLASSPATH
app_process /system/bin coach.daemon.Daemon /data/nemesis/hybridcoach restore
exit 0
