#!/usr/bin/env bash
set -euo pipefail
pkg=org.ladybird.androidport
mkdir -p screenshots
trap 'tail -20 "$RUNNER_TEMP/emulator.log"; timeout 6 adb logcat -b crash -d | tail -50' ERR
timeout 20 adb wait-for-device
for i in {1..90}; do
    if [[ "$(adb shell getprop sys.boot_completed | tr -d '\r')" == 1 ]]; then break; fi
    sleep 2
done
adb shell input keyevent 82
adb install -r "${APK:-app/build/outputs/apk/debug/app-debug.apk}"
adb shell wm density 360
adb shell wm size 900x1960
adb shell am start -W -n "$pkg/.MainActivity"
sleep 3
capture() {
    adb exec-out screencap -p > "screenshots/$1.png"
    adb shell uiautomator dump /sdcard/mira.xml >/dev/null
    adb pull /sdcard/mira.xml "screenshots/$1.xml"
}
capture cover
grep -q 'Mira' screenshots/cover.xml
python3 - <<'PYTHON'
import re, subprocess, xml.etree.ElementTree as ET
gear = ET.parse('screenshots/cover.xml').find(".//*[@content-desc='Настройки']")
x1, y1, x2, y2 = map(int, re.findall(r'[0-9]+', gear.get('bounds')))
subprocess.run(['adb', 'shell', 'input', 'tap', str((x1+x2)//2), str((y1+y2)//2)], check=True)
PYTHON
sleep 2
capture settings
grep -q 'Вкладка инкогнито' screenshots/settings.xml
grep -q 'Оформление' screenshots/settings.xml
adb shell input keyevent 4
sleep 1
adb shell am start -W -n "$pkg/.MainActivity" -a android.intent.action.VIEW -d https://example.com/
for i in {1..10}; do
    sleep 2
    capture web
    if grep -q 'Example Domain' screenshots/web.xml; then break; fi
done
grep -q 'Example Domain' screenshots/web.xml
pid=$(adb shell pidof "$pkg")
adb shell wm size 2070x1935
sleep 3
capture unfolded
grep -q 'Example Domain' screenshots/unfolded.xml
grep -q 'Вкладки' screenshots/unfolded.xml
test "$pid" = "$(adb shell pidof "$pkg")"
adb shell wm size 900x1960
sleep 3
capture folded
grep -q 'Example Domain' screenshots/folded.xml
test "$pid" = "$(adb shell pidof "$pkg")"
if [[ -z "${APK:-}" ]]; then
    adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
    adb shell am instrument -w "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee instrument.log
    grep -Fq 'OK (1 test)' instrument.log
fi
