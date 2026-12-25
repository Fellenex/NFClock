# Requirements

## Purpose

NFClock is an Android alarm clock for heavy sleepers. The poster names two reasons they sleep through alarms:

1. They turn the alarm off and accidentally fall back asleep.
2. They get used to the ringing and stop hearing it.

NFClock answers the first with an NFC tag placed far from the bed, and the second with alarm sets whose ringtone changes.

## Terms

| Term | Meaning |
|---|---|
| Alarm set | What the user creates and sees in the list. It holds the times, days, mode, silencing style and sounds. |
| Alarm | One scheduled ring within an alarm set. |
| Interval | The gap between the start of one alarm and the start of the next. |
| Mode | Classic, Snooze or Marathon. Controls how many alarms there are and whether they can be paused. |
| Silencing style | NFC tap, screen tap or math puzzle. What the user must do to end the alarm set. |
| Silence | End the whole alarm set for that day. |
| Snooze | Pause the current alarm until the next one in the set. |
| Ringtone set | An ordered list of one or more sounds used by an alarm set. |
| Registered tag | An NFC tag the user has scanned and named in the app. |

"Silencing style" is always used for how an alarm ends. The final 2015 screens labelled both that and the mode as "Mode".

## How to read the tables

**Source** says where each requirement comes from:

- **P1** to **P4**: the poster's phase 1 to 4 text or images
- **D1** to **D10**: a decision in [decisions.md](decisions.md)
- **Q1** to **Q14**: a proposed default in [decisions.md](decisions.md) that has not been confirmed
- **Derived**: not in the poster, but another requirement fails without it

**Priority** is *Must* or *Should* for the first release. Priorities are proposed, not confirmed.

## Alarm sets

| ID | Requirement | Priority | Source |
|---|---|---|---|
| SET-1 | The user can create, edit and delete alarm sets. | Must | P2 |
| SET-2 | The user can turn an alarm set on or off from the home screen without opening it. | Must | P2, P4 |
| SET-3 | An alarm set has a mode: Classic, Snooze or Marathon. | Must | D2 |
| SET-4 | A Classic alarm has one time. It has no end time or interval. | Must | D2 |
| SET-5 | A Snooze or Marathon set has a start time, an end time and an interval. | Must | P1, D1 |
| SET-6 | The interval can be "None", in which case the set rings once, at the start time. | Must | P2, D1 |
| SET-7 | An end time earlier than the start time means the next day. | Must | Q1 |
| SET-8 | The user can select any combination of the seven days. | Must | P3, P4 |
| SET-9 | "Repeat" makes the set recur every week on its selected days. It is unavailable when no day is selected. | Must | P2 |
| SET-10 | An alarm set can have a name. | Must | P4 |
| SET-11 | Vibration can be turned on or off per alarm set. | Must | P2, P4 |
| SET-12 | The user chooses one or more sounds, in order, from the phone's alarm sounds or their own audio files. | Must | P1, D7, Q11 |
| SET-13 | The app refuses to save an invalid alarm set and says which field is wrong. | Must | Derived |

## Ringing

| ID | Requirement | Priority | Source |
|---|---|---|---|
| RING-1 | Each alarm starts at its scheduled minute, including when the phone is idle or locked. | Must | Derived |
| RING-2 | An unanswered alarm rings until the next alarm in the set takes over. | Must | D9 |
| RING-3 | In Snooze mode, the user can pause the current alarm. The next alarm rings as scheduled. | Must | P1, D2 |
| RING-4 | In Marathon mode, there is no way to pause. | Must | P1, D2 |
| RING-5 | The last alarm in a set, and a Classic alarm, rings until silenced or until a time limit (10 minutes proposed). | Must | D10 |
| RING-6 | When the time limit is reached, the app leaves a "missed alarm" notification. | Must | D10 |
| RING-7 | Each alarm uses the next sound in the ringtone set, returning to the first after the last. | Must | D7 |
| RING-8 | The ringing screen shows the current time, the alarm set's name and how to silence it. | Must | Derived |
| RING-9 | The ringing screen appears over the lock screen and turns the display on. | Must | Derived |
| RING-10 | Alarms use the phone's alarm volume, not its media or ring volume. | Must | Derived |
| RING-11 | If two alarm sets ring at once, only the most recently started one sounds. Each is silenced separately. | Must | Q10 |

## Silencing

| ID | Requirement | Priority | Source |
|---|---|---|---|
| SIL-1 | An alarm set has one silencing style: NFC tap, screen tap or math puzzle. | Must | P2, D5 |
| SIL-2 | Completing the silencing action ends the whole set for that day. A repeating set returns on its next day. | Must | P1, D3 |
| SIL-3 | NFC tap: only the registered tag chosen for that alarm set works. | Must | D4 |
| SIL-4 | Tapping any other tag does not stop the alarm, and the screen says it is the wrong tag. | Must | D4 |
| SIL-5 | Math puzzle: the alarm keeps ringing until the puzzle is solved. A wrong answer gives a new problem. | Must | D5, Q7 |
| SIL-6 | A ringing NFC alarm offers an emergency stop that is deliberately slow. | Must | D6, Q6 |
| SIL-7 | If NFC is off when an NFC alarm rings, the ringing screen says so and links to the system setting. | Must | Derived |
| SIL-8 | While an alarm set is ringing or snoozed, it cannot be edited, turned off or deleted in the app. | Must | Derived |

SIL-8 closes an easy way around the tag: opening the home screen and switching the alarm off.

## NFC tags

| ID | Requirement | Priority | Source |
|---|---|---|---|
| TAG-1 | The user can register a tag by scanning it and giving it a name. | Must | D4 |
| TAG-2 | The user can rename and remove registered tags. | Must | D4 |
| TAG-3 | A tag used by an alarm set cannot be removed until that set uses another tag or style. | Must | Derived |
| TAG-4 | The user can register a tag while creating an alarm set. | Should | Derived |
| TAG-5 | The app warns when a tag cannot be recognised reliably, and does not register it. | Must | Q8 |
| TAG-6 | On a phone without NFC, the app installs and works, with NFC tap unavailable. | Must | Q9 |

## Screens

| Screen | Contents | Source |
|---|---|---|
| Home | Current time and date; the alarm sets with times, name, days and on/off switch; "Create New Alarm"; route to Settings | P2, P4 |
| Create / edit alarm set | All fields in SET-3 to SET-12, plus silencing style, tag and ringtone set. Edit also has delete. | P2, P4 |
| Ringing | RING-8, the silencing action, and snooze in Snooze mode | Derived |
| Tags | List, register, rename, remove | D4 |
| Settings | Clock style (12 or 24 hour), default vibration pattern, default alarm sound, route to Tags | P2 |

| ID | Requirement | Priority | Source |
|---|---|---|---|
| UI-1 | Each alarm set in the list shows when it will next ring. | Should | P1, P2 |
| UI-2 | With no alarm sets, the home screen says so and points to creating one. | Should | P1 |
| UI-3 | New alarm sets start with the default sound from Settings. | Should | P2 |
| UI-4 | Fields that do not apply to the chosen mode or silencing style are hidden. | Must | Derived |

The phase 4 screens are the visual starting point because they came after user testing.

## Reliability

| ID | Requirement | Priority | Source |
|---|---|---|---|
| REL-1 | Alarms are restored after a restart, including before the user first unlocks the phone. | Must | Derived |
| REL-2 | A restart during an alarm set does not end it. Ringing resumes if the set is still in progress. | Must | Derived |
| REL-3 | Alarms are recalculated when the time, date or time zone changes. | Must | Derived |
| REL-4 | If a chosen sound is missing or unplayable, the alarm plays a built-in sound. | Must | Derived |
| REL-5 | If a permission needed for ringing is missing, the app says so before the user relies on an alarm. | Must | Derived |

## Technical constraints

| ID | Constraint | Source |
|---|---|---|
| TECH-1 | Written in Kotlin. The 2015 Java code is reference only, for the reasons in [legacy-app.md](legacy-app.md). | Request |
| TECH-2 | Runs on Android 8.0 (API 26) and later. | D8 |
| TECH-3 | Meets Google Play's policies and target API level at the time of release. | D8 |
| TECH-4 | Works fully offline and needs no account. | Derived |

## Platform findings

Checked against Android's documentation on 2026-12-24.

| Finding | Effect |
|---|---|
| Phones usually look for tags [when the screen is unlocked](https://developer.android.com/develop/connectivity/nfc/nfc). | **Biggest risk.** With a secure lock, the user probably has to unlock before tapping the tag. The documentation does not cover a ringing screen shown over the lock screen, so test this on real phones first. |
| Apps targeting Android 13 or later can declare [`USE_EXACT_ALARM`](https://developer.android.com/develop/background-work/services/alarms), which is granted automatically and subject to Play policy. | Suits an alarm clock. Android 12 uses `SCHEDULE_EXACT_ALARM`, which can be revoked, so REL-5 applies. |
| Alarms are [cancelled at shutdown](https://developer.android.com/develop/background-work/services/alarms). | REL-1 needs a restart handler. |
| Before the first unlock, only [device-protected storage](https://developer.android.com/privacy-and-security/direct-boot) is readable. | Alarm sets and tag IDs must be stored there. Chosen audio files may be unreadable, so REL-4 applies. |
| From Android 14, [full-screen alerts](https://developer.android.com/about/versions/14/behavior-changes-14) are limited to calling and alarm apps, and the user can turn them off. | NFClock should qualify. REL-5 applies. |
| Foreground services need a [declared type](https://developer.android.com/develop/background-work/services/fgs/service-types). `systemExempted` is open to apps holding an exact alarm permission. `mediaPlayback` cannot start from the restart broadcast on Android 15 and later. | Choose the type during technical design. |

## Out of scope for the first release

Proposed, not confirmed:

- iOS, Wear OS and tablet-specific layouts
- Accounts, sync and backup to a server
- Sleep tracking
- Moving data from the 2015 app, which the poster describes as not yet launched
