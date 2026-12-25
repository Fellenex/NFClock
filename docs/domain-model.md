# Domain model

This describes the concepts and rules, not the Kotlin classes or database tables. Terms are defined in [requirements.md](requirements.md#terms).

## Entities

```mermaid
classDiagram
    class AlarmSet {
        name
        enabled
        selectedDays
        repeatsWeekly
        vibrate
    }
    class Schedule {
        <<Classic, Snooze or Marathon>>
        startTime
        endTime
        interval
    }
    class SilencingStyle {
        <<NFC tap, screen tap or math puzzle>>
    }
    class RingtoneSet {
        sounds, in order
    }
    class RegisteredTag {
        name
        tagIdentifier
    }
    class RingingSession {
        date
        currentAlarmNumber
        state
    }
    class Settings {
        clockStyle
        defaultVibrationPattern
        defaultSound
    }
    AlarmSet "1" *-- "1" Schedule
    AlarmSet "1" *-- "1" SilencingStyle
    AlarmSet "1" *-- "1" RingtoneSet
    SilencingStyle "0..*" --> "0..1" RegisteredTag : NFC tap only
    AlarmSet "1" --> "0..*" RingingSession : one per day it rings
```

A **ringing session** is one day's run of an alarm set. It is separate from the alarm set because silencing ends today's session and leaves the set on for its next day.

## Rules

### Alarm set

1. A Classic schedule has a start time only. A Snooze or Marathon schedule also has an end time and an interval.
2. The interval is a whole number of minutes, at least 1 and no longer than the time from start to end. It can also be "None".
3. The start and end times of a Snooze or Marathon set must differ.
4. An end time earlier than the start time falls on the next day. The set belongs to the day it starts. *(Q1)*
5. NFC tap requires a registered tag. The other styles have none.
6. A ringtone set has at least one sound.
7. "Repeat" requires at least one selected day.

### Alarm times

Alarms ring at the start time and then once per interval, up to and including the end time.

| Mode | Start | End | Interval | Alarms |
|---|---|---|---|---|
| Classic | 07:00 | | | 07:00 |
| Marathon | 08:00 | 09:00 | 15 | 08:00, 08:15, 08:30, 08:45, 09:00 |
| Snooze | 08:00 | 09:00 | 25 | 08:00, 08:25, 08:50 *(Q2)* |
| Snooze | 10:30 | 11:30 | None | 10:30 |
| Marathon | 23:50 | 00:10 | 10 | 23:50, 00:00, 00:10 the next day |

### Days

| Days selected | Repeat | Result |
|---|---|---|
| None | Unavailable | Rings once, at the next occurrence of the start time, then the set turns off *(Q3)* |
| One or more | Off | Rings once on each selected day, then the set turns off *(Q3)* |
| One or more | On | Rings every week on the selected days |

### Sounds

Alarm number *n* in a session uses sound number *n* in the ringtone set, wrapping around at the end. With sounds A and B and five alarms, the order is A, B, A, B, A. Every session starts again from the first sound.

A snoozed alarm still counts, so the next alarm always has the next sound.

## Ringing session

```mermaid
stateDiagram-v2
    [*] --> Ringing : start time
    Ringing --> Ringing : next alarm is due, next sound
    Ringing --> Snoozed : user snoozes (Snooze mode, not the last alarm)
    Snoozed --> Ringing : next alarm is due
    Ringing --> Silenced : silencing action completed
    Snoozed --> Silenced : silencing action completed
    Ringing --> EmergencyStopped : emergency stop completed (NFC tap only)
    Ringing --> Missed : last alarm reaches the time limit
    Silenced --> [*]
    EmergencyStopped --> [*]
    Missed --> [*]
```

- **Silenced**, **EmergencyStopped** and **Missed** all end the session, so no more alarms ring that day.
- The last alarm cannot be snoozed because there is no later alarm to resume. *(Q4)*
- The time limit counts from the start of the last alarm. A 08:00 to 09:00 Marathon set can therefore ring until 09:10.
- A user who snoozes can still silence the set before the next alarm. *(Q5)*

## Worked examples

**Marathon, 08:00 to 09:00, every 15 minutes, NFC tap, sounds A and B**

| Time | Event | Result |
|---|---|---|
| 08:00 | Alarm 1 starts | Sound A |
| 08:15 | Nobody has responded | Sound B takes over with no silence between |
| 08:20 | User taps a bank card | Still ringing, "wrong tag" shown |
| 08:22 | User taps the registered tag | Silent. 08:30, 08:45 and 09:00 are cancelled. |

**Snooze, 07:00 to 07:30, every 10 minutes, math puzzle, sounds A and B**

| Time | Event | Result |
|---|---|---|
| 07:00 | Alarm 1 starts | Sound A |
| 07:02 | User snoozes | Quiet until 07:10 |
| 07:10 | Alarm 2 starts | Sound B |
| 07:20 | Alarm 3 starts | Sound A |
| 07:30 | Alarm 4, the last, starts | Sound B. Snooze is not offered. |
| 07:40 | Time limit reached | Silent, "missed alarm" notification |
