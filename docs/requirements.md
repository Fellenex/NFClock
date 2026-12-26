# Requirements

## Contents

- [Purpose](#purpose)
- [Terms](#terms)
- [How to read the tables](#how-to-read-the-tables)
- [Alarm sets](#alarm-sets)
- [Ringing](#ringing)
- [Silencing](#silencing)
- [NFC tags](#nfc-tags)
- [Screens](#screens)
- [Reliability](#reliability)
- [Technical constraints](#technical-constraints)
- [Platform findings](#platform-findings)
  - [Reading tags on a locked phone](#reading-tags-on-a-locked-phone)
- [Out of scope for the first release](#out-of-scope-for-the-first-release)

## Purpose

NFClock is an Android alarm clock for heavy sleepers. The poster names two reasons they sleep through alarms:

1. They turn the alarm off and accidentally fall back asleep.
2. They get used to the ringing and stop hearing it.

NFClock answers the first with an NFC tag placed far from the bed, and the second with alarm sets whose ringtone changes.

## Terms

| Term | Meaning |
|---|---|
| Alarm set | What the user creates and sees in the list. It holds the times, days, mode, silencing style and sounds. |
| Alarm | One ring within an alarm set. |
| Interval | In Marathon mode, the gap between the start of one alarm and the start of the next. |
| Snooze interval | In Classic mode, how long a snooze lasts. |
| Mode | Classic or Marathon. Classic is a standard alarm that can be snoozed. Marathon is a run of alarms that cannot. |
| Silencing style | NFC tap, screen tap or math puzzle. What the user must do to end the alarm set. |
| Silence | End the whole alarm set for that day. |
| Skip | Silence an alarm set before it starts. |
| Snooze | Pause a Classic alarm. It rings again after the snooze interval. |
| Ringtone set | An ordered list of one or more sounds used by an alarm set. |
| Registered tag | An NFC tag that the user has named and the app has written its own code to. |

"Silencing style" is always used for how an alarm ends. The final 2015 screens labelled both that and the mode as "Mode".

## How to read the tables

**Source** says where each requirement comes from:

- **P1** to **P4**: the [2015 poster's](https://github.com/Fellenex/NFClock/blob/6e52bf142edcc08bb4bb26f9e734225a1a597bd9/Poster325.pdf) phase 1 to 4 text or images
- **D1** to **D33**: a decision in [product-decisions.md](product-decisions.md)
- **Derived**: not in the poster, but another requirement fails without it

Every requirement here is needed for the first release *(D27)*.

## Alarm sets

| ID | Requirement | Source |
|---|---|---|
| SET-1 | The user can create, edit and delete alarm sets. | P2 |
| SET-2 | The user can turn an alarm set on or off from the home screen without opening it. | P2, P4 |
| SET-3 | An alarm set has a mode: Classic or Marathon. | D2 |
| SET-4 | A Classic alarm has one time and a snooze interval, which starts at a default value. | D2, D14, D28 |
| SET-5 | A Marathon set has a start time, an end time and an interval. | P1, D1 |
| SET-6 | Both kinds of interval are required, in whole minutes. | D23 |
| SET-7 | An end time earlier than the start time means the next day. | D11 |
| SET-8 | The user can select any combination of the seven days. The set rings on those days every week. | P3, P4, D13 |
| SET-9 | With no days selected, the set rings every day, and the form says so. | D13 |
| SET-10 | An alarm set can have a name. | P4 |
| SET-11 | Vibration can be turned on or off per alarm set. | P2, P4 |
| SET-12 | The user chooses one or more sounds, in order, from the phone's alarm sounds or their own audio files. | P1, D7, D21 |
| SET-13 | An alarm set stays in the list, on or off, until the user deletes it. | D13 |
| SET-14 | The app refuses to save an invalid alarm set and says which field is wrong. | Derived |

## Ringing

| ID | Requirement | Source |
|---|---|---|
| RING-1 | Each alarm starts at its scheduled minute, including when the phone is idle or locked. | Derived |
| RING-2 | An unanswered Marathon alarm rings until the next alarm in the set takes over. | D9 |
| RING-3 | In Classic mode, the user can snooze. The alarm rings again after the snooze interval, and can be snoozed again. | P1, D14, D29 |
| RING-4 | In Marathon mode, there is no way to pause. | P1, D2 |
| RING-5 | A Classic alarm, and the last alarm in a Marathon set, rings until silenced or for 10 minutes, whichever is first. | D10 |
| RING-6 | When the time limit is reached, the app leaves a "missed alarm" notification. | D10 |
| RING-7 | Each alarm, including each ring after a snooze, uses the next sound in the ringtone set, returning to the first after the last. | D7 |
| RING-8 | The ringing screen shows the current time, the alarm set's name and how to silence it. | Derived |
| RING-9 | The ringing screen appears over the lock screen and turns the display on. | Derived |
| RING-10 | Alarms use the phone's alarm volume, not its media or ring volume. The volume buttons work as normal. | Derived, D22 |
| RING-11 | If two alarm sets overlap, the one that would run latest continues and the other ends for that day. | D20 |
| RING-12 | During a phone call, an alarm vibrates and plays quietly. It returns to full volume when the call ends. | D31 |

## Silencing

| ID | Requirement | Source |
|---|---|---|
| SIL-1 | An alarm set has one silencing style: NFC tap, screen tap or math puzzle. | P2, D5 |
| SIL-2 | Completing the silencing action ends the whole set for that day. It returns on its next day. | P1, D3 |
| SIL-3 | NFC tap: only the registered tag chosen for that alarm set works. | D4 |
| SIL-4 | Tapping any other tag does not stop the alarm, and the screen says it is the wrong tag. | D4 |
| SIL-5 | Math puzzle: the alarm keeps ringing until the puzzle is solved. A wrong answer gives a new question. | D5 |
| SIL-6 | A ringing NFC alarm offers an emergency stop: hold a button for 30 seconds, then type a displayed sentence. The alarm keeps ringing meanwhile. | D6, D16 |
| SIL-7 | If NFC is off when an NFC alarm rings, the ringing screen says so and links to the system setting. | Derived |
| SIL-8 | While an alarm set is ringing or snoozed, it cannot be edited, turned off or deleted in the app. | Derived |
| SIL-9 | The math puzzle has an easy, medium or hard setting per alarm set. | D17, D25 |
| SIL-10 | A snoozed alarm can be silenced before it rings again. | D15 |
| SIL-11 | From 4 hours before a set starts, the user can skip it for that day by completing its silencing action in the app. | D15 |
| SIL-12 | If the phone is locked when an NFC alarm rings, the ringing screen asks the user to unlock it and then tap the tag. The alarm keeps ringing until the tag is read. Unlocking alone does not silence it. | Derived |
| SIL-13 | Snooze, screen tap, the math puzzle and the emergency stop all work without unlocking the phone. | D30 |
| SIL-14 | While an alarm set is ringing or snoozed, the app refuses to save or turn on another set that would take over from it. | Derived |
| SIL-15 | With an accessibility tool on, the emergency stop also accepts one press to start its 30 seconds and another to cancel. | D33 |

SIL-8 closes an easy way around the tag: opening the home screen and switching the alarm off.

## NFC tags

| ID | Requirement | Source |
|---|---|---|
| TAG-1 | The user can register a tag by scanning it and giving it a name. The app writes its own code to the tag. | D4, D18 |
| TAG-2 | The user can rename and remove registered tags. | D4 |
| TAG-3 | A tag used by an alarm set cannot be removed until that set uses another tag or style. | Derived |
| TAG-4 | The user can register a tag while creating an alarm set. | Derived |
| TAG-5 | The app refuses a tag it cannot write to, and says why. | D18 |
| TAG-6 | On a phone without NFC, the app installs and works, with NFC tap unavailable. | D19 |
| TAG-7 | The app asks before overwriting a tag that holds anything other than an NFClock code. | Derived |
| TAG-8 | If a tag already has an NFClock code, the app uses that code and does not rewrite the tag. | D32 |

## Screens

| Screen | Contents | Source |
|---|---|---|
| Home | Current time and date; the alarm sets with times, name, days and on/off switch; "Create New Alarm"; route to Settings | P2, P4 |
| Create / edit alarm set | All fields in SET-3 to SET-12, plus silencing style, tag and puzzle difficulty. Edit also has delete. | P2, P4 |
| Ringing | RING-8, the silencing action, and snooze in Classic mode | Derived |
| Tags | List, register, rename, remove | D4 |
| Settings | Clock style (12 or 24 hour), default vibration pattern, default alarm sound, route to Tags | P2 |

| ID | Requirement | Source |
|---|---|---|
| UI-1 | Each alarm set in the list shows when it will next ring. | P1, P2 |
| UI-2 | With no alarm sets, the home screen says so and points to creating one. | P1 |
| UI-3 | New alarm sets start with the default sound from Settings. | P2 |
| UI-4 | Fields that do not apply to the chosen mode or silencing style are hidden. | Derived |
| UI-5 | Within 4 hours of starting, a set is shown as "upcoming" and offers to skip that day. | D15 |

The phase 4 screens are the visual starting point because they came after user testing.

## Reliability

| ID | Requirement | Source |
|---|---|---|
| REL-1 | Alarms are restored after a restart, including before the user first unlocks the phone. | Derived |
| REL-2 | A restart during an alarm set does not end it. Ringing resumes if the set is still in progress. | Derived |
| REL-3 | Alarms are recalculated when the time, date or time zone changes. | Derived |
| REL-4 | If a chosen sound is missing or unplayable, the alarm plays the app's bundled sound. | D21 |
| REL-5 | If a missing permission or a phone setting would stop an alarm from ringing, the app says so before the user relies on it. | Derived |

## Technical constraints

| ID | Constraint | Source |
|---|---|---|
| TECH-1 | Written in Kotlin. The 2015 Java code is reference only, for the reasons in [legacy-app.md](legacy-app.md). | Request |
| TECH-2 | Runs on Android 8.0 (API 26) and later. | D8 |
| TECH-3 | Meets Google Play's policies and target API level at the time of release. | D8 |
| TECH-4 | Works fully offline and needs no account. | Derived |
| TECH-5 | The application ID is `io.github.fellenex.nfclock`. | D24 |

## Platform findings

Checked against Android's documentation on 2026-12-24.

| Finding | Effect |
|---|---|
| Stock Android does not look for tags while the phone is locked, even when an app is showing over the lock screen. See [Reading tags on a locked phone](#reading-tags-on-a-locked-phone). | The user must unlock before tapping the tag, so SIL-12 and SIL-13 apply. |
| Apps targeting Android 13 or later can declare [`USE_EXACT_ALARM`](https://developer.android.com/develop/background-work/services/alarms), which is granted automatically and subject to Play policy. | Suits an alarm clock. Android 12 uses `SCHEDULE_EXACT_ALARM`, which can be revoked, so REL-5 applies. |
| Alarms are [cancelled at shutdown](https://developer.android.com/develop/background-work/services/alarms). | REL-1 needs a restart handler. |
| Before the first unlock, only [device-protected storage](https://developer.android.com/privacy-and-security/direct-boot) is readable. | Alarm sets and tag codes must be stored there. Chosen audio files may be unreadable, so REL-4 applies. |
| From Android 14, [full-screen alerts](https://developer.android.com/about/versions/14/behavior-changes-14) are limited to calling and alarm apps, and the user can turn them off. | NFClock should qualify. REL-5 applies. |
| Foreground services need a [declared type](https://developer.android.com/develop/background-work/services/fgs/service-types). `systemExempted` is open to apps holding an exact alarm permission. `mediaPlayback` cannot start from the restart broadcast on Android 15 and later. | Choose the type during technical design. |

### Reading tags on a locked phone

Android's documentation only says that phones [usually look for tags when the screen is unlocked](https://developer.android.com/develop/connectivity/nfc/nfc), so this comes from Android's own source code.

- **The rule:** the NFC service [switches on tag reading only when the screen is on and unlocked](https://android.googlesource.com/platform/packages/modules/Nfc/+/refs/tags/android-16.0.0_r1/NfcNci/src/com/android/nfc/NfcService.java#4529). The check comes before it looks at what the app in front has asked for, so neither reader mode nor foreground dispatch gets around it. The rule is the same in Android 8, 12, 14 and 16.
- **Showing over the lock screen does not count as unlocked.** In a trial on an Android 16 emulator, the phone still reported itself as locked while an alarm screen covered the lock screen.
- **Apps cannot change it.** Reading on the lock screen needs [an unlock handler](https://android.googlesource.com/platform/packages/modules/Nfc/+/refs/tags/android-16.0.0_r1/framework/java/android/nfc/NfcAdapter.java#2239), which only system apps can register.
- **Reading resumes on unlock.** The service rechecks the lock state as soon as the user unlocks.
- **A small exception:** Android 16 [can use a looser check](https://android.googlesource.com/platform/packages/modules/Nfc/+/refs/tags/android-16.0.0_r1/NfcNci/src/com/android/nfc/NfcInjector.java#355), depending on the phone's configuration. Tags may then be read while the lock screen is still showing, if there is no PIN or face unlock has already recognised the user.

Manufacturers can change this code. Galaxy S22 owners [describe the same limit](https://eu.community.samsung.com/t5/galaxy-s22-series/using-nfc-on-locked-phone/td-p/6618135/page/4), though individual reports are not all consistent. SIL-12 works in either case, because a tag that is read early simply silences the alarm sooner. It still needs checking on real phones, ideally from two manufacturers, before release.

## Out of scope for the first release

Confirmed in D27:

- iOS, Wear OS and tablet-specific layouts
- Accounts, sync and backup to a server
- Sleep tracking
- Moving data from the 2015 app, which the poster describes as not yet launched
