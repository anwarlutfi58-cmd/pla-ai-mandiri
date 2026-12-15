#!/usr/bin/env bash
# Tangkapan layar asli PLA AI Mandiri di emulator: Beranda, Ngobrol, jawaban.
set -euo pipefail
mkdir -p tangkapan
adb wait-for-device
adb install -r app-release.apk
adb shell am start -n id.pla.aimandiri/.MainActivity
sleep 4
adb exec-out screencap -p > tangkapan/01-beranda.png

ketuk_teks() {
  adb shell uiautomator dump /sdcard/layar.xml >/dev/null
  adb pull /sdcard/layar.xml /tmp/layar.xml >/dev/null
  python3 - "$1" <<'PY' > /tmp/titik.txt
import re, sys
xml = open('/tmp/layar.xml', encoding='utf-8').read()
target = sys.argv[1]
for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
    if target in m.group(1):
        x = (int(m.group(2)) + int(m.group(4))) // 2
        y = (int(m.group(3)) + int(m.group(5))) // 2
        print(x, y)
        break
else:
    for m in re.finditer(r'content-desc="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        if target in m.group(1):
            x = (int(m.group(2)) + int(m.group(4))) // 2
            y = (int(m.group(3)) + int(m.group(5))) // 2
            print(x, y)
            break
PY
  read -r X Y < /tmp/titik.txt
  echo "Ketuk '$1' di $X,$Y"
  adb shell input tap "$X" "$Y"
  sleep 2
}

ketuk_teks "Ngobrol dengan kecerdasan buatan"
adb exec-out screencap -p > tangkapan/02-ngobrol.png
ketuk_teks "Contoh: berapa 123"
adb shell input text "Berapa%20123%20ditambah%20456"
sleep 1
adb shell input keyevent 4
sleep 2
ketuk_teks "Kirim pertanyaan"
sleep 2
adb exec-out screencap -p > tangkapan/03-jawaban.png
ls -l tangkapan
