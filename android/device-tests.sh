#!/bin/sh
# Runs the device tests (N-12) on one emulator. Gradle's own connectedAndroidTest would also run them on
# any phone that is attached, and would replace the release on it.
#   ./device-tests.sh emulator-5554            all of them
#   ./device-tests.sh emulator-5554 record     store the screens as they are now
set -e
case "$1" in emulator-*) ;; *) echo "Name an emulator, such as emulator-5554. Never a phone." >&2; exit 1 ;; esac
cd "$(dirname "$0")"
: "${JAVA_HOME:=/Applications/Android Studio.app/Contents/jbr/Contents/Home}"
export JAVA_HOME
ADB="$(sed -n 's/^sdk.dir=//p' local.properties)/platform-tools/adb -s $1"
./gradlew -q assembleDebug assembleDebugAndroidTest
$ADB logcat -b crash -c
$ADB install -r -t app/build/outputs/apk/debug/app-debug.apk >/dev/null
$ADB install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk >/dev/null
$ADB shell input keyevent KEYCODE_WAKEUP
$ADB shell wm dismiss-keyguard
# The stored screens show the brightness slider, which needs this, where this puts it.
$ADB shell appops set dev.oneos.launcher WRITE_SETTINGS allow
$ADB shell settings put system screen_brightness 10
# As if the user had allowed each. Those the SMS role brings are among them: given back by TextsTest, the role would
# otherwise take them away again, and Android stops Settle, and the tests in it, when it does.
for p in CALL_PHONE SEND_SMS READ_CONTACTS READ_CALL_LOG READ_SMS READ_CALENDAR RECORD_AUDIO RECEIVE_SMS RECEIVE_MMS RECEIVE_WAP_PUSH READ_PHONE_STATE POST_NOTIFICATIONS; do
  $ADB shell pm grant dev.oneos.launcher android.permission.$p
  $ADB shell pm set-permission-flags dev.oneos.launcher android.permission.$p user-set
done
# The tests use made-up data. This is the launcher itself, with the phone's own. Looked at from the install on, since
# Android opens its home app again at once, and after two crashes Settle shows its plain screen.
$ADB shell am start -n dev.oneos.launcher/.LauncherActivity >/dev/null
sleep 8
if $ADB logcat -b crash -d | grep -q 'Process: dev.oneos.launcher'; then echo "the launcher crashes when it is opened" >&2; exit 1; fi
RECORD=""
[ "$2" = record ] && RECORD=1 && set -- "$1" -e record true -e class dev.oneos.launcher.ScreensTest || set -- "$1"
shift
# Settle is the emulator's home app: installing it starts it again, and the two must not overlap.
sleep 5
OUT=$(perl -e 'alarm 1500; exec @ARGV' $ADB shell am instrument -w "$@" dev.oneos.launcher.test/androidx.test.runner.AndroidJUnitRunner)
echo "$OUT" | grep -E '^OK|FAILURES|Tests run|^[0-9]+\) |AssertionError|Error:|Process crashed' || echo "$OUT" | tail -20
if [ "$RECORD" ]; then
  rm -rf app/src/androidTest/assets/screens && mkdir -p app/src/androidTest/assets
  $ADB pull /sdcard/Android/data/dev.oneos.launcher/files/screens app/src/androidTest/assets/ >/dev/null && echo "stored $(ls app/src/androidTest/assets/screens | wc -l | tr -d ' ') screens"
fi
echo "$OUT" | grep -q '^OK'
