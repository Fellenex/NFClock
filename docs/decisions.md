# Decisions and open questions

The poster's text and its four generations of mockups disagree in places and leave some behaviour out. This page records how each gap was settled.

## Decided

Confirmed by the project owner on 2026-12-24.

### Alarm sets and scheduling

| ID | Question | What the sources say | Decision |
|---|---|---|---|
| D1 | What is the interval? | Text: "how many minutes each alarm in the set will ring". Mockups: 07:45 to 08:15 with 15 minutes. | The gap between alarms. |
| D2 | Which modes exist? | Text: Snooze and Marathon. Phase 3 screens: Marathon and Classic. Code: Marathon and Single. | Two. Classic is a standard alarm: one time, which can be snoozed or turned off. Marathon is a run of alarms that cannot be paused. The poster's separate Snooze mode is merged into Classic. |
| D11 | Can an alarm set cross midnight? | Not covered. | Yes. It belongs to the day it starts. |
| D12 | If the interval does not divide evenly, does an extra alarm ring at the end time? | Not covered. | No. 08:00 to 09:00 every 25 minutes ends with 08:50. |
| D13 | How do days and repeating work? | Every design has a "Repeat" option beside the days. | There is no Repeat option. Selected days always mean every week, and no days means every day. Alarm sets are stored until deleted, and switched on or off as needed. |
| D14 | How does snooze work? | Text: "user can pause current alarm". | Classic only. The alarm rings again after a snooze interval, which has a default value. |
| D20 | What if two alarm sets ring at once? | Not covered. | The set that would run latest continues. The other ends for that day. |
| D23 | Can the interval be "None"? | Wireframe: yes. | No. Classic mode covers a single alarm. |

### Ringing and silencing

| ID | Question | What the sources say | Decision |
|---|---|---|---|
| D3 | What does silencing stop? | Text: "To turn off an alarm set, user must tap phone against NFC chip". | The whole set for that day. |
| D5 | Which silencing styles are in the first release? | Text: NFC tap or classic. Wireframe and code: also a math puzzle. | NFC tap, screen tap and math puzzle. |
| D6 | What if the tag cannot be used? | Not covered. | A deliberately slow emergency stop. |
| D7 | How does a ringtone set play? | Text: "set of ringtones for an alarm set". The code stores one sound. | In order, one sound per alarm, then back to the first. |
| D9 | What if nobody responds to a Marathon alarm? | Not covered. | It rings until the next alarm takes over. |
| D10 | What if a Classic alarm, or the last Marathon alarm, is not silenced? | Text: "end time: last alarm stops ringing". | It rings for up to 10 minutes, past the end time if needed, then leaves a "missed alarm" notification. |
| D15 | Can a set be silenced when it is not ringing? | Not covered. | Yes, while snoozed and from 4 hours before it starts. Silencing early skips that day only. |
| D16 | What exactly is the emergency stop? | Not covered. | Hold a button for 30 seconds, then type a displayed sentence. The alarm keeps ringing throughout. |
| D17 | How hard is the math puzzle? | Not covered. | Each alarm set has an easy, medium or hard setting. |
| D21 | Where do sounds come from? | Mockups name commercial songs. | The phone's alarm sounds and the user's own audio files. One bundled sound is the backup. |
| D22 | Can the user turn the volume down while an alarm rings? | Not covered. | Yes. The volume buttons work as normal. |

### NFC tags and release

| ID | Question | What the sources say | Decision |
|---|---|---|---|
| D4 | Which NFC tag works? | Text: "NFC chip (placed far from bed)". No setup screen is shown. | Tags are registered and named. Each NFC alarm set uses one of them. |
| D8 | Who is the app for? | Text: launch on the Play Store. | Play Store release, Android 8.0 and later. |
| D18 | How is a tag recognised? | Not covered. | The app writes its own code to the tag, so tags must be writable. |
| D19 | Can the app be installed on phones without NFC? | Not covered. | Yes, with NFC tap unavailable. |
| D24 | What application ID will the release use? | Code: `com.project.team16.nfclock`. | `io.github.fellenex.nfclock`. It cannot change after the first upload. |

D1, D2, D10, D13 and D23 deliberately differ from the poster.

### Consequences worth knowing

- **There are no one-time alarms (D13).** An alarm for tomorrow only has to be switched off afterwards, or it rings again.
- **An overlap can swap the silencing style (D20).** If a longer screen-tap set starts while an NFC set is ringing, the NFC set ends and a screen tap is enough.
- **Bank cards and other read-only tags cannot be registered (D18).** The user needs a blank or rewritable tag.

## Open

Small details filled in while writing these documents. None has been confirmed.

| ID | Question | Proposed default |
|---|---|---|
| Q15 | What are the math difficulty levels? | Easy: one two-digit addition. Medium: three two-digit additions or subtractions. Hard: five, including multiplication. New sets start on Medium. |
| Q16 | What if two overlapping sets would finish at the same time? | The one already ringing continues. |
| Q17 | Are the priorities and the out-of-scope list in [requirements.md](requirements.md) right? | As written there. |
| Q18 | What is the default snooze interval? | 10 minutes, and the user can change it per alarm. |
| Q19 | Is there a limit on how many times an alarm can be snoozed? | No limit. Marathon is the mode for people who would keep snoozing. |
