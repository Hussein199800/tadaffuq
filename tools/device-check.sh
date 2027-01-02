#!/usr/bin/env bash
# تجربة نسخة التجربة على محاكٍ حقيقي (CI فقط): تشغيل، قراءة رابط مقطع بمحرك الفيديو، تنزيله، والتأكد من الملف.
# الاستعمال: tools/device-check.sh <apk>
set -u
PKG=com.tadaffuq.app.beta
OUT=${OUT:-build/device}; mkdir -p "$OUT"
shot() { adb exec-out screencap -p > "$OUT/$1.png"; }
dump() { adb shell uiautomator dump /sdcard/w.xml >/dev/null 2>&1 && adb exec-out cat /sdcard/w.xml > "$OUT/w.xml"; }
# يضغط أول عنصر نصه مطابق تماماً
tap() {
  python3 - "$OUT/w.xml" "$@" <<'P' | { read -r x y && [ -n "$x" ] && adb shell input tap "$x" "$y"; }
import re,sys
t=open(sys.argv[1],encoding='utf8',errors='ignore').read()
for w in sys.argv[2:]:
    for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',t):
        if m[1]==w: a=list(map(int,m.groups()[1:])); print((a[0]+a[2])//2,(a[1]+a[3])//2); sys.exit()
P
}
adb install -r "$1" || exit 1
adb shell pm grant $PKG android.permission.POST_NOTIFICATIONS
adb logcat -c
adb shell am start -W -n $PKG/com.tadaffuq.app.MainActivity; sleep 12; shot 1_home
good=1
for url in "https://www.youtube.com/watch?v=aqz-KE-bpKQ" "https://www.dailymotion.com/video/x8q5yqt" "https://www.ted.com/talks/sir_ken_robinson_do_schools_kill_creativity"; do
  echo "== $url"
  adb shell am start -n $PKG/com.tadaffuq.app.MainActivity -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "'$url'" >/dev/null
  ready=0
  for _ in $(seq 1 24); do
    sleep 5; dump || continue
    if grep -qE 'text="(Audio only|صوت فقط)"' "$OUT/w.xml"; then ready=1; break; fi
    if grep -qE 'text="(Technical details|التفاصيل التقنية)"' "$OUT/w.xml"; then tap "Technical details" "التفاصيل التقنية"; sleep 2; dump; break; fi
  done
  shot "2_sheet_$good$ready$RANDOM"
  if [ $ready = 1 ]; then
    grep -oE 'text="[^"]{2,}"' "$OUT/w.xml" | head -25
    tap "360p" ; sleep 1; dump; tap "Download" "تنزيل"
    for i in $(seq 1 30); do sleep 6; [ "$i" = 2 ] && shot 3_running; adb shell find /sdcard/Download -name "'*.mp4'" | grep -q mp4 && { good=0; break; }; done
    sleep 3; shot 4_after; break
  else grep -oE 'text="[^"]{2,}"' "$OUT/w.xml" | tail -6; adb shell input keyevent BACK; sleep 2; fi
done
echo "== الملفات"; adb shell "find /sdcard/Download -type f -exec ls -l {} +"
adb pull /sdcard/Download "$OUT/files" >/dev/null 2>&1
find "$OUT/files" -name '*.mp4' -exec ffprobe -v error -show_entries stream=codec_name,width,height:format=duration -of compact {} \;
echo "== أعطال"; adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime" -A12 | head -60
adb logcat -d -b crash | head -40
exit $good
