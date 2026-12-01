#!/usr/bin/env bash
# Measure real frame timings on a connected device.
#
# "60fps minimum" is not something you verify by reading code. This script is the
# only honest way: it drives the app and reads the platform's own frame stats.
#
#   ./tools/fps-check.sh                 # Sell screen, 30s scroll
#   ./tools/fps-check.sh com.aistudio.lkpos.wkyvbc 60
#
# Requires: adb, a device (or emulator) with USB debugging, and an INSTALLED
# RELEASE build. Debug builds are not representative — R8 is off and the frame
# cost of Compose's debug tooling alone is enough to miss 60fps.
set -euo pipefail

PKG="${1:-com.aistudio.lkpos.wkyvbc}"
SECS="${2:-30}"

if ! command -v adb >/dev/null; then
  echo "error: adb not found. Install platform-tools and put it on PATH." >&2
  exit 2
fi
if ! adb shell pm list packages | grep -q "$PKG"; then
  echo "error: $PKG is not installed on the device." >&2
  exit 2
fi
if adb shell dumpsys package "$PKG" | grep -q "flags=.*DEBUGGABLE"; then
  echo "WARNING: this is a DEBUGGABLE build. Numbers will be pessimistic and are" >&2
  echo "         not a valid pass/fail for the 60fps target." >&2
fi

echo "== resetting frame stats"
adb shell dumpsys gfxinfo "$PKG" reset >/dev/null

echo "== open the Sell screen on the device, then this script will watch for ${SECS}s"
echo "   (scroll continuously with your finger during the window)"
sleep "$SECS"

echo
echo "== frame summary (janky = missed the vsync deadline)"
adb shell dumpsys gfxinfo "$PKG" framestats | awk '
  /^Janky frames/ {print}
  /^Total frames rendered/ {print}
  /^50th percentile/ {print}
  /^90th percentile/ {print}
  /^95th percentile/ {print}
  /^99th percentile/ {print}
  /^Number Missed Vsync/ {print}
  /^Number Slow UI thread/ {print}
  /^Number Slow bitmap uploads/ {print}
  /^Number Slow issue draw commands/ {print}
'

echo
echo "== per-frame percentiles from the raw table"
adb shell dumpsys gfxinfo "$PKG" framestats | awk -F, '
  /^---PROFILEDATA---/ {inblock = !inblock; next}
  inblock && $1 ~ /^[0-9]+$/ && NR > 3 {
    # columns: Flags,IntendedVsync,Vsync,OldestInputEvent,NewestInputEvent,
    #          HandleInputStart,AnimationStart,PerformTraversalsStart,DrawStart,
    #          SyncQueued,SyncStart,IssueDrawCommandsStart,SwapBuffers,
    #          FrameCompleted
    dur = ($14 - $2) / 1000000.0
    if (dur > 0 && dur < 1000) { n++; d[n] = dur; sum += dur }
  }
  END {
    if (n == 0) { print "  no frame data captured (did you scroll?)"; exit }
    asort(d)
    printf "  frames          %d\n", n
    printf "  mean frame      %.2f ms  (%.0f fps)\n", sum/n, 1000/(sum/n)
    printf "  median          %.2f ms\n", d[int(n*0.50)]
    printf "  p90             %.2f ms\n", d[int(n*0.90)]
    printf "  p99             %.2f ms\n", d[int(n*0.99)]
    printf "  worst           %.2f ms\n", d[n]
    # 16.67ms = 60fps, 11.11ms = 90fps
    bad = 0; for (i=1;i<=n;i++) if (d[i] > 16.67) bad++
    printf "  frames >16.7ms  %d  (%.1f%%)\n", bad, 100*bad/n
    print ""
    if (d[int(n*0.99)] <= 16.67)
      print "  PASS at 60fps — 99%% of frames landed inside one vsync."
    else
      print "  FAIL at 60fps — p99 exceeds 16.67ms. Check the slow-UI-thread count"
    if (d[int(n*0.90)] <= 11.11)
      print "  PASS at 90fps"
    else
      print "  (not yet 90fps — p90 above 11.11ms)"
  }
'
