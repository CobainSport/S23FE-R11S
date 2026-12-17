#!/usr/bin/env bash
# Battery / memory diagnostics over adb.
#   ./scripts/collect_diag.sh           collect dumps + print summary into diag/<timestamp>/
#   ./scripts/collect_diag.sh --reset   reset batterystats to start a clean measurement
# Raw dumps hold app names and other personal data: diag/ is git-ignored.
set -euo pipefail

REPO="$(cd "$(dirname "$0")/.." && pwd)"
adb get-state >/dev/null

if [[ "${1:-}" == "--reset" ]]; then
    adb shell dumpsys batterystats --reset
    echo "batterystats reset. Unplug the phone, leave the screen off, run again later without --reset."
    exit 0
fi

OUT="$REPO/diag/$(date +%Y%m%d-%H%M%S)"
mkdir -p "$OUT"; cd "$OUT"

adb shell dumpsys batterystats > batterystats.txt
adb shell dumpsys battery      > battery.txt
adb shell dumpsys meminfo      > meminfo.txt
adb shell cat /proc/meminfo    > procmeminfo.txt
adb shell dumpsys power        > power.txt
adb shell "top -b -n 1 -m 30"  > top.txt
adb shell "uptime; getprop ro.build.display.id; getprop ro.unica.version; getprop ro.lineage.version; uname -r" > info.txt
adb shell "pm list packages -U" | tr -d '\r' > packages.txt

# Section "since last charge" only
sed -n '/^Statistics since last charge/,$p' batterystats.txt > since.txt

# "1d 2h 3m 4s 5ms" -> hours
dur='function h(s,  n,t,i,x,v){n=split(s,t," ");v=0;for(i=1;i<=n;i++){x=t[i];
  if(x~/^[0-9]+d$/)v+=x*24;else if(x~/^[0-9]+h$/)v+=x+0;else if(x~/^[0-9]+m$/)v+=x/60;
  else if(x~/^[0-9]+s$/)v+=x/3600;else if(x~/^[0-9]+ms$/)v+=x/3600000}return v}'

awk "$dur"'
/^  Time on battery: /            {sub(/^  Time on battery: /,"");          sub(/ \(.*/,""); tb=h($0)}
/^  Time on battery screen off: / {sub(/^  Time on battery screen off: /,""); sub(/ \(.*/,""); toff=h($0)}
/^  Screen on: /                  {sub(/^  Screen on: /,"");                sub(/ \(.*/,""); son=h($0)}
/^  Device full idling: /         {sub(/^  Device full idling: /,"");       sub(/ \(.*/,""); deep=h($0)}
/^  Discharge: /                  {dis=$2}
/^  Screen off discharge: /       {doff=$4}
/^  Screen on discharge: /        {don=$4}
/^  Device deep doze discharge: / {ddeep=$5}
END{
  printf "On battery        : %.1f h, discharge %s mAh\n", tb, dis
  if (toff>0) printf "Screen off        : %.1f h, %s mAh -> %.0f mA avg\n", toff, doff, doff/toff
  if (son>0)  printf "Screen on         : %.1f h, %s mAh -> %.0f mA avg\n", son, don, don/son
  if (deep>0) printf "Deep doze         : %.1f h, %s mAh -> %.0f mA avg\n", deep, ddeep, ddeep/deep
}' since.txt | tee summary.txt

{
  echo; echo "== Top kernel wakelocks";  sed -n '/All kernel wake locks:/,+10p'  since.txt | tail -n +2
  echo; echo "== Top partial wakelocks"; sed -n '/All partial wake locks:/,+10p' since.txt | tail -n +2
  echo; echo "== Top wakeup reasons";    sed -n '/All wakeup reasons:/,+10p'     since.txt | tail -n +2
  echo; echo "== Memory";                grep -E '^(MemTotal|MemFree|MemAvailable|SwapTotal|SwapFree):' procmeminfo.txt
} | cut -c1-160 | tee -a summary.txt

echo; echo "Saved: $OUT"
