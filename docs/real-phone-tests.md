# Tests that need a real phone

What the emulator cannot show, so someone has to check it by hand. The emulator has no sound, no NFC, nothing to feel vibrating, and none of the changes that manufacturers make to Android. In our trial it could not enter a phone call either.

Add to this list whenever something turns out to need a real phone. Anything that only needs a different Android version or setting belongs on an emulator instead.

After a check, fill in its result with the phone, its Android version, the date and what happened, such as "Pixel 8, Android 16, 2027-01-10: passed". Use at least two manufacturers before release, one of them Samsung.

## Ready to test

These are in the app since step 3 of the [build order](technical-design.md#build-order).

| Check | What should happen | From | Result |
|---|---|---|---|
| Listen to an alarm | The sound is clear, loops without a gap, and is loud enough to wake someone | RING-10 | |
| Press the volume buttons while it rings | Only the alarm volume changes. The media and ring volumes make no difference. | RING-10 | |
| Set an alarm with vibration on, and one with it off | The first vibrates half a second on, half a second off, until stopped. The second does not vibrate. | SET-11 | |
| Have an alarm start during a phone call, then hang up | It vibrates and plays quietly, even if vibration is off for that alarm. Full volume returns after the call. | RING-12 | |
| Answer a call while an alarm is ringing | It turns quiet and vibrates, and the caller can still be heard | RING-12 | |
| Do both again with an internet call, such as WhatsApp | The same as a phone call | RING-12 | |
| Have an alarm start while music plays in another app | The music pauses and the alarm keeps ringing, even if the music is started again | [Ringing](technical-design.md#ringing) | |
| Have an alarm start with Bluetooth or wired headphones connected | Note whether the phone's own speaker also plays. The docs do not cover this yet. | New | |
| Leave the phone locked and unplugged overnight, without opening NFClock | It rings on time in the morning, and the screen turns on | RING-1, RING-9, [Risks](technical-design.md#risks) | |
| Restart the phone, leave it locked, and wait for an alarm | It rings. Some manufacturers block apps from starting after a restart. | REL-1, [Risks](technical-design.md#risks) | |

## After step 5: NFC

| Check | What should happen | From | Result |
|---|---|---|---|
| Register a blank tag | It is formatted if needed, written, read back and saved | TAG-1 | |
| Register a tag that already has an NFClock code | The code is kept and the tag is not rewritten | TAG-8 | |
| Register a tag that holds something else | The app asks before overwriting it | TAG-7 | |
| Register a read-only tag, and one that is too small | The app refuses each one and says why | TAG-5 | |
| Take the tag away while it is being written | The app says so and starts again | [NFC tags](technical-design.md#nfc-tags) | |
| Tap the right tag while the alarm rings | The alarm stops, and no other app opens while the tag stays there | SIL-3 | |
| Tap another tag, and a bank card | The alarm keeps ringing and the screen says it is the wrong tag | SIL-4 | |
| Tap the tag while the phone is locked | Usually nothing, until the phone is unlocked. Some phones may read it early, which silences the alarm. | SIL-12, [the finding](requirements.md#reading-tags-on-a-locked-phone) | |
| Unlock, then walk to the tag and tap it | Unlocking alone does not stop the alarm. The screen stays on during the walk, and the tag stops it. | SIL-12 | |
| Turn NFC off and let an NFC alarm ring | The screen says so and links to the setting. The tag works once NFC is on. | SIL-7 | |
| On a Samsung phone, turn off its separate setting for reading tags | Note whether tags are still read, and whether the app can detect it | [Risks](technical-design.md#risks) | |
| Tap the tag with the phone in its usual case | It is still read | New | |
