# NFC lock test

A throwaway app that answers one question: **can NFClock read a tag while the phone is locked and the alarm is showing over the lock screen?**

It sets a real alarm 15 seconds ahead. When the alarm goes off, a test screen appears over the lock screen and records whether your tag is read before and after unlocking. It makes no sound and never writes to a tag.

## What you need

- An Android phone with NFC, on Android 8.0 or later, with a PIN, pattern or password
- An NFC tag. A blank sticker is best, because the real app will need a writable tag.
- Docker Desktop and [Task](https://taskfile.dev) on the computer

## Put the app on the phone

Run the commands from the repository root.

**Over Wi-Fi (Android 11 or later).** The phone and computer must be on the same network.

1. On the phone, turn on Developer options: Settings > About phone, then tap "Build number" seven times.
2. In Developer options, turn on "Wireless debugging" and open it.
3. Tap "Pair device with pairing code", then run this with the address and code shown there:

   ```
   task pair ADDR=192.168.1.20:37123 CODE=123456
   ```

4. Close that box. Run this with the address on the main Wireless debugging screen, which has a **different port**:

   ```
   task connect ADDR=192.168.1.20:41555
   ```

5. Install and open the app:

   ```
   task nfc-test:install
   ```

**By copying the file.** Run `task nfc-test:build`, copy `spikes/nfc-lock-test/build/outputs/apk/debug/nfc-lock-test-debug.apk` to the phone and open it there.

## Run the test

1. Open "NFC Lock Test" and tap anything it lists under "Fix these first".
2. Tap "Test: Reader mode", then **lock the phone straight away** with the power button.
3. Wait for the test screen, up to 15 seconds. It should say **LOCKED**.
4. Hold the tag against the back of the phone for 10 seconds, moving it slowly. The NFC spot is usually near the top or the middle.
5. Tap "Unlock" and enter your PIN. Use the PIN rather than a fingerprint or face, so the phone cannot unlock early.
6. Hold the tag there again, then tap "Finish".
7. Repeat with "Test: Foreground dispatch".

Results are listed in the app and can be selected and copied. With the phone connected, `task nfc-test:logs` shows them live.

## What the results mean

| Read while locked | Read while unlocked | Meaning for NFClock |
|---|---|---|
| Yes | Yes | Tapping the tag can silence the alarm directly. The best case. |
| No | Yes | The user must unlock first, so the ringing screen has to ask for that. |
| No | No | The test is not valid. Check that NFC is on, and try another spot or tag. |

If the result says "Started locked: no", the phone was not locked in time, so run it again.

One phone is not proof for all phones. Try a second brand if you can, because manufacturers change how NFC behaves.
