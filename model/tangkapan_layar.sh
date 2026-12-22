#!/usr/bin/env bash
# Tangkapan layar asli PLA AI Mandiri di emulator: Beranda, Ngobrol, jawaban.
set -euo pipefail
mkdir -p tangkapan
adb wait-for-device
adb install -r app-release.apk
adb shell am start -n id.pla.aimandiri/.MainActivity
sleep 4
adb exec-out screencap -p > tangkapan/01-beranda.png

cari_titik() {
  adb shell uiautomator dump /sdcard/layar.xml >/dev/null 2>&1 || return 1
  adb pull /sdcard/layar.xml /tmp/layar.xml >/dev/null 2>&1 || return 1
  python3 - "$1" <<'PYEOF'
import re, sys
xml = open('/tmp/layar.xml', encoding='utf-8').read()
target = sys.argv[1]
for atribut in ('text', 'content-desc'):
    for m in re.finditer(atribut + r'="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        if target in m.group(1):
            print((int(m.group(2)) + int(m.group(4))) // 2, (int(m.group(3)) + int(m.group(5))) // 2)
            sys.exit(0)
sys.exit(1)
PYEOF
}

ketuk_teks() {
  local titik=""
  for percobaan in 1 2 3 4 5 6; do
    if titik=$(cari_titik "$1"); then break; fi
    if [ "$percobaan" -le 3 ]; then
      adb shell input swipe 540 1500 540 700 300
    else
      adb shell input swipe 540 700 540 1600 300
    fi
    sleep 1
  done
  if [ -z "$titik" ]; then
    echo "Tidak ketemu di layar: $1" >&2
    return 1
  fi
  echo "Ketuk '$1' di $titik"
  adb shell input tap $titik
  sleep 2
}

ketuk_teks "Ngobrol dengan kecerdasan buatan"
adb exec-out screencap -p > tangkapan/02-ngobrol.png
ketuk_teks "Daftar pertanyaan"
adb exec-out screencap -p > tangkapan/02b-daftar-pertanyaan.png
ketuk_teks "Tolong putarkan musik dong"
adb exec-out screencap -p > tangkapan/03-tanya-lagu.png
ketuk_teks "Tulis pertanyaan"
adb shell input text "Ada%sApa%sDenganmu"
sleep 1
adb shell input keyevent 4
sleep 1
ketuk_teks "Kirim pertanyaan"
sleep 2
adb shell input tap 540 1305
sleep 2
adb exec-out screencap -p > tangkapan/04-putar-lagu.png
adb shell input keyevent 4
sleep 2
ketuk_teks "Tulis pertanyaan"
adb shell input text "Buka%saplikasi%sPLA%sStore"
sleep 1
adb shell input keyevent 4
sleep 1
ketuk_teks "Kirim pertanyaan"
adb exec-out screencap -p > tangkapan/05-buka-store.png
ketuk_teks "Tulis pertanyaan"
adb shell input text "lagi%sapa"
sleep 1
adb shell input keyevent 4
sleep 1
ketuk_teks "Kirim pertanyaan"
adb exec-out screencap -p > tangkapan/06-lagi-apa.png
ketuk_teks "Tulis pertanyaan"
adb shell input text "ingat%snama%ssaya%sLutfi"
sleep 1
adb shell input keyevent 4
sleep 1
ketuk_teks "Kirim pertanyaan"
ketuk_teks "Tulis pertanyaan"
adb shell input text "apa%syang%skamu%singat%stentang%ssaya"
sleep 1
adb shell input keyevent 4
sleep 1
ketuk_teks "Kirim pertanyaan"
adb exec-out screencap -p > tangkapan/07-ingatan.png
adb shell input keyevent 4
sleep 2
ketuk_teks "Percakapan tersimpan"
adb exec-out screencap -p > tangkapan/08-tersimpan.png
adb shell input keyevent 4
sleep 2
ketuk_teks "Pengaturan"
adb exec-out screencap -p > tangkapan/09-pengaturan.png
ketuk_teks "Model kecerdasan buatan"
adb exec-out screencap -p > tangkapan/10-model.png
ls -l tangkapan
