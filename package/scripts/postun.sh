#!/system/bin/sh
# An update takes the old version off first, too, and must not lose the drives. NEMESIS runs this from a copy called postun-<id>.sh
# when it's really uninstalled, and from the package's own folder when it's an update. That's how the two are told apart.
export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
case "$0" in
 */postun-hybrid.coach.sh)
  [ -d /data/nemesis/hybridcoach ] && rm -r /data/nemesis/hybridcoach
  exit 0 ;;
esac
# should another NEMESIS do it differently: the drives and settings go when the app hasn't come back two minutes later
(
 trap '' HUP
 sleep 120
 [ -d /data/data/io.github.hybridcoach ] || rm -r /data/nemesis/hybridcoach
) </dev/null >/dev/null 2>&1 &
exit 0
