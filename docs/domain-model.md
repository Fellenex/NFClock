# Domain model

This describes the concepts and rules, not the Kotlin classes or database tables. Terms are defined in [requirements.md](requirements.md#terms).

## Entities

```mermaid
%%{init: {'theme': 'default', 'themeVariables': {'lineColor': '#768390', 'textColor': '#768390', 'classText': '#1f2328'}}}%%
classDiagram
    class AlarmSet {
        name
        enabled
        selectedDays
        vibrate
    }
    class AlarmSchedule {
        <<Classic or Marathon>>
        startTime
        snoozeInterval, Classic only
        endTime, Marathon only
        interval, Marathon only
    }
    class SilencingStyle {
        <<NFC tap, screen tap or math puzzle>>
        difficulty, math puzzle only
    }
    class RingtoneSet {
        sounds, in order
    }
    class RegisteredTag {
        name
        codeWrittenToTag
    }
    class AlarmSession {
        date
        currentAlarmNumber
        state
    }
    class Settings {
        clockStyle
        defaultVibrationPattern
        defaultSound
    }
    AlarmSet "1" *-- "1" AlarmSchedule
    AlarmSet "1" *-- "1" SilencingStyle
    AlarmSet "1" *-- "1" RingtoneSet
    SilencingStyle "0..*" --> "0..1" RegisteredTag : NFC tap only
    AlarmSet "1" --> "0..*" AlarmSession : one per day it rings
```

An **alarm session** is one day's run of an alarm set. It is separate from the alarm set because silencing ends today's session and leaves the set on for its next day.

## Rules

### Alarm set

1. A Classic schedule has a start time and a snooze interval. A Marathon schedule has a start time, an end time and an interval.
2. Both intervals are a whole number of minutes, at least 1. A Marathon interval is no longer than the time from start to end.
3. The start and end times of a Marathon set must differ.
4. An end time earlier than the start time falls on the next day. The set belongs to the day it starts.
5. NFC tap requires a registered tag. The other styles have none.
6. A math puzzle has a difficulty. The other styles have none.
7. A ringtone set has at least one sound.
8. An alarm set exists until the user deletes it. Ringing never deletes it or switches it off.

### Alarm times

A Classic alarm rings at its start time, and again after each snooze. A Marathon set rings at the start time and then once per interval, up to and including the end time.

| Mode | Start | End | Interval | Alarms |
|---|---|---|---|---|
| Classic | 07:00 | | | 07:00, then only after a snooze |
| Marathon | 08:00 | 09:00 | 15 | 08:00, 08:15, 08:30, 08:45, 09:00 |
| Marathon | 08:00 | 09:00 | 25 | 08:00, 08:25, 08:50 |
| Marathon | 23:50 | 00:10 | 10 | 23:50, 00:00, 00:10 the next day |

### Days

| Days selected | While switched on |
|---|---|
| None | Rings every day |
| One or more | Rings every week on those days |

### Sounds

Alarm number *n* in a session uses sound number *n* in the ringtone set, wrapping around at the end. With sounds A and B and five alarms, the order is A, B, A, B, A. Every session starts again from the first sound.

Each ring after a snooze counts as the next alarm, so it has the next sound.

## Alarm session

```mermaid
%%{init: {'theme': 'default', 'themeVariables': {'lineColor': '#768390'}}}%%
stateDiagram-v2
    [*] --> Upcoming : 4 hours before the start
    Upcoming --> Ringing : start time
    Upcoming --> Skipped : silencing action completed
    Upcoming --> Superseded : a set that runs later is already in progress
    Ringing --> Ringing : next alarm is due, next sound (Marathon only)
    Ringing --> Snoozed : user snoozes (Classic only)
    Snoozed --> Ringing : snooze interval ends, next sound
    Ringing --> Silenced : silencing action completed
    Snoozed --> Silenced : silencing action completed
    Ringing --> EmergencyStopped : emergency stop completed (NFC tap only)
    Ringing --> Missed : time limit reached with no later alarm due
    Ringing --> Superseded : another set that runs later takes over
    Snoozed --> Superseded : another set that runs later takes over
    Skipped --> [*]
    Silenced --> [*]
    EmergencyStopped --> [*]
    Missed --> [*]
    Superseded --> [*]
```

- Every end state means no more alarms from that set that day. The set stays on for its next day.
- **Skipped** needs the same action as silencing: the tag, the tap or the puzzle. Switching the set off in the list is different, because that lasts until it is switched back on.
- The emergency stop is only offered while ringing.
- A Classic alarm can be snoozed any number of times.
- The time limit is 10 minutes from when the last alarm was due, or the latest ring of a Classic alarm. If the phone is switched on at 07:06, a 07:00 Classic alarm rings until 07:10. A 08:00 to 09:00 Marathon set can therefore ring until 09:10.
- A user who snoozes can still silence the alarm before it rings again.

### Overlapping sets

When a set is due to start while another is ringing or snoozed, compare when each would finish if nobody responded: the start of its last alarm plus 10 minutes. For a Classic alarm, that is its current ring, or its next one if it is snoozed. The later one continues, and the other ends for that day. On a tie, the set already in progress continues, because a new set only takes over if it runs later. If neither was ringing, for example because the phone was off, the one that started earlier continues.

| In progress | Due to start | Result |
|---|---|---|
| 07:00 to 08:00, every 15 | 07:30 to 08:30, every 15 | The second takes over at 07:30 |
| 07:00 to 08:00, every 15 | Classic at 07:30 | The first continues. The Classic alarm does not ring. |

## Worked examples

**Marathon, 08:00 to 09:00, every 15 minutes, NFC tap, sounds A and B**

| Time | Event | Result |
|---|---|---|
| 08:00 | Alarm 1 starts | Sound A |
| 08:15 | Nobody has responded | Sound B takes over with no silence between |
| 08:20 | User taps a bank card | Still ringing, "wrong tag" shown |
| 08:22 | User taps the registered tag | Silent. 08:30, 08:45 and 09:00 are cancelled. |

**Classic, 07:00, snooze interval 10 minutes, math puzzle, sounds A and B**

| Time | Event | Result |
|---|---|---|
| 07:00 | Alarm starts | Sound A |
| 07:02 | User snoozes | Quiet until 07:12 |
| 07:12 | Snooze ends | Sound B |
| 07:13 | User snoozes again | Quiet until 07:23 |
| 07:23 | Snooze ends | Sound A |
| 07:33 | Time limit reached | Silent, "missed alarm" notification |
