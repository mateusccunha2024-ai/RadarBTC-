#!/usr/bin/env bash
# Smoke test obrigatório do Jarvis no emulador Android.
# Falha quando o app fecha, o autoteste termina com erro ou não termina dentro do limite.
set -Eeuo pipefail
set -x

PKG=com.cunhac.btcradar
APK=$(find app/build/outputs/apk/debug -maxdepth 1 -name '*.apk' -print -quit)
if [[ -z "$APK" ]]; then
  echo "APK de teste não encontrado" >&2
  exit 1
fi
mkdir -p smoke
STATUS=smoke/status.txt
: > "$STATUS"
FAIL=0
SELFTEST_OK=0
SELFTEST_ERROR=0

adb install -r -g "$APK" || adb install -r "$APK"
adb shell pm grant "$PKG" android.permission.RECORD_AUDIO || true
adb logcat -c

alive() { adb shell pidof "$PKG" >/dev/null 2>&1; }

# 1) Abrir o Jarvis sem carregar modelos.
adb shell am start -W -n "$PKG/.MainActivity" --ez jarvis true
sleep 25
adb exec-out screencap -p > smoke/1-jarvis-aberto.png
if alive; then
  echo "1 abrir o Jarvis: app aberto" >> "$STATUS"
else
  echo "1 abrir o Jarvis: APP FECHOU" >> "$STATUS"
  FAIL=1
fi

# 2) Autoteste completo: IA leve, respostas, fallback após queda simulada, voz e microfone.
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" --ez jarvis true --ez jarvisSelfTest true
for i in $(seq 1 100); do
  sleep 10
  CURRENT_LOG="$(adb logcat -d -s RadarBTC:I || true)"
  if grep -q "selftest: fim ok" <<<"$CURRENT_LOG"; then
    SELFTEST_OK=1
    echo "2 teste completo: terminou com sucesso (${i}0 s)" >> "$STATUS"
    break
  fi
  if grep -q "selftest: fim com erro" <<<"$CURRENT_LOG"; then
    SELFTEST_ERROR=1
    echo "2 teste completo: FALHOU (${i}0 s)" >> "$STATUS"
    break
  fi
  if ! alive; then
    echo "2 teste completo: APP FECHOU depois de ${i}0 s" >> "$STATUS"
    FAIL=1
    break
  fi
  if [[ "$i" = "40" ]]; then
    adb exec-out screencap -p > smoke/2a-meio.png
  fi
done
adb exec-out screencap -p > smoke/2-teste-completo.png
if [[ "$SELFTEST_OK" -ne 1 || "$SELFTEST_ERROR" -ne 0 ]]; then
  echo "FALHA: autoteste não terminou com marcador 'selftest: fim ok'" >> "$STATUS"
  FAIL=1
fi
if alive; then
  echo "2 fim: app aberto" >> "$STATUS"
else
  echo "2 fim: APP FECHOU" >> "$STATUS"
  FAIL=1
fi

# 3) Abrir novamente depois do teste (os modelos já foram baixados).
adb shell am force-stop "$PKG"
adb shell am start -W -n "$PKG/.MainActivity" --ez jarvis true
sleep 20
adb exec-out screencap -p > smoke/3-reaberto.png
if alive; then
  echo "3 reabrir com modelos: app aberto" >> "$STATUS"
else
  echo "3 reabrir com modelos: APP FECHOU" >> "$STATUS"
  FAIL=1
fi

adb logcat -d > smoke/logcat-completo.txt
grep -E "RadarBTC|FATAL|AndroidRuntime|DEBUG   :|libc  |lowmemorykiller|lmkd|Process $PKG|ANR in" smoke/logcat-completo.txt | tail -n 500 > smoke/logcat.txt || true
grep -h "selftest" smoke/logcat.txt >> "$STATUS" || true
grep -A30 "FATAL EXCEPTION" smoke/logcat-completo.txt | head -n 80 > smoke/fechamento.txt || true
adb shell run-as "$PKG" cat files/jarvis/ultimo-fechamento.txt > smoke/ultimo-fechamento.txt 2>/dev/null || true

if grep -q "APP FECHOU" "$STATUS"; then FAIL=1; fi
cat "$STATUS"
exit "$FAIL"
