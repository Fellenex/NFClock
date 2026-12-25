# Decisions and open questions

The poster's text and its four generations of mockups disagree in places and leave some behaviour out. This page records how each gap was settled.

## Decided

Confirmed by the project owner on 2026-12-24.

| ID | Question | What the sources say | Decision |
|---|---|---|---|
| D1 | What is the interval? | Text: "how many minutes each alarm in the set will ring". Mockups: 07:45 to 08:15 with 15 minutes, and one with "None". | The gap between alarms. "None" rings once, at the start time. |
| D2 | Which modes exist? | Text: Snooze and Marathon. Phase 3 screens: Marathon and Classic. Code: Marathon and Single. | All three: Classic (one alarm), Snooze (a set that can be paused) and Marathon (a set that cannot). |
| D3 | What does silencing stop? | Text: "To turn off an alarm set, user must tap phone against NFC chip". | The whole set for that day. |
| D4 | Which NFC tag works? | Text: "NFC chip (placed far from bed)". No setup screen is shown. | Tags are registered and named. Each NFC alarm set uses one of them. |
| D5 | Which silencing styles are in the first release? | Text: NFC tap or classic. Wireframe and code: also a math puzzle. | NFC tap, screen tap and math puzzle. |
| D6 | What if the tag cannot be used? | Not covered. | A deliberately slow emergency stop. |
| D7 | How does a ringtone set play? | Text: "set of ringtones for an alarm set". The code stores one sound. | In order, one sound per alarm, then back to the first. |
| D8 | Who is the app for? | Text: launch on the Play Store. | Play Store release, Android 8.0 and later. |
| D9 | What if nobody responds to an alarm? | Not covered. | It rings until the next alarm takes over. |
| D10 | What if the last alarm is not silenced? | Text: "end time: last alarm stops ringing". | It rings past the end time up to a limit, then leaves a "missed alarm" notification. |

D1 and D10 deliberately differ from the poster's wording.

## Open

Each has a proposed default, which the other documents assume wherever it matters. None has been confirmed.

| ID | Question | Proposed default |
|---|---|---|
| Q1 | Can an alarm set cross midnight? | Yes. It belongs to the day it starts. |
| Q2 | If the interval does not divide evenly, does an extra alarm ring at the end time? | No. 08:00 to 09:00 every 25 minutes ends with 08:50. |
| Q3 | What happens with no days selected, or with days selected but Repeat off? | It rings once at the next occurrence, or once on each selected day. The set then turns off. |
| Q4 | Can a Classic alarm, or the last alarm in a Snooze set, be snoozed? | No. Snooze means "until the next alarm", and there isn't one. |
| Q5 | Can the user silence a set while it is snoozed, or before it starts? | While snoozed, yes. Before it starts, no: the user turns the set off instead. |
| Q6 | What exactly is the emergency stop? | Hold a button for 30 seconds, then type a displayed sentence. The alarm keeps ringing throughout. |
| Q7 | How hard is the math puzzle? | Three problems in a row using two-digit addition and subtraction. No difficulty setting at first. |
| Q8 | How is a tag recognised? | By its built-in ID, without writing to the tag. Some cards and phones present a different ID each time, so registration scans twice and rejects a mismatch. |
| Q9 | Can the app be installed on phones without NFC? | Yes, with NFC tap unavailable. |
| Q10 | What if two alarm sets ring at once? | Only the most recently started one sounds. Each must be silenced separately. |
| Q11 | Where do sounds come from? | The phone's alarm sounds and the user's own audio files. The songs named in the mockups are not bundled. |
| Q12 | Can the user turn the volume down while an alarm rings? | Yes at first. Preventing it is a possible later option. |
| Q13 | Is the "None" interval still needed? | Kept, as D1 says. It now does the same thing as Classic, with an end time that has no effect, so removing it would simplify the form. |
| Q14 | What application ID will the Play Store release use? | Needs a choice before the first upload, since it cannot change afterwards. The old one is `com.project.team16.nfclock`. |

Q13 and Q14 are the two most worth settling before building starts.
