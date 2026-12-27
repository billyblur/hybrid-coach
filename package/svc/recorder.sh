#!/system/bin/sh
# Hybrid Coach's recorder: reads the car (the only thing it ever sets is the ambient light, and only if you turned that on) and keeps the drives in /data/nemesis/hybridcoach.
D=${0%/*}/..
mkdir -p /data/nemesis/hybridcoach
chmod 700 /data/nemesis/hybridcoach
CLASSPATH=$D/bin/coach.jar
export CLASSPATH
exec app_process /system/bin coach.daemon.Daemon /data/nemesis/hybridcoach
