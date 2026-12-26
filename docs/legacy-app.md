# The 2015 app

What the existing Java code does, from reading it at commit `3641f53`. The code has since been removed, but it is still in the git history. It has not been built or run. It targets Android 5.0 with Gradle 2.2.1.

**In short:** the screens for managing alarms mostly exist. The features that make it NFClock do not.

## Coverage

| Feature | State |
|---|---|
| Home screen with clock, list and on/off switch | Built |
| Create, edit and delete an alarm set | Built, with bugs |
| Days, repeat, name | Built |
| Choosing a sound | One sound only, through the system ringtone picker |
| Vibrate | Saved, but never used when ringing |
| Interval | Saved, but never used. Only the start time is scheduled. |
| End time | Saved and displayed, but never affects ringing |
| Mode (Marathon and so on) | Fixed text on the form. Not saved. |
| Silencing style | Fixed text on the form. Not saved. |
| NFC | Not started. There is no NFC permission and no tag-reading code. |
| Math puzzle | A name in an unused list |
| Snooze | Not started |
| Settings | A menu entry that does nothing |
| Restoring alarms after a restart | Attempted, using the faulty scheduling below |

## Bugs worth not repeating

| Where | Problem |
|---|---|
| `AlarmManagerExtra.setAlarms` | Compares the day of the week with the day of the **month**. From the 8th onwards, a non-repeating alarm is never scheduled. |
| `AlarmManagerExtra.setAlarms` | Days are shifted by one, so selecting Monday schedules Sunday. |
| `AlarmManagerExtra.setAlarms` | Crashes when there are no alarm sets, for example after deleting the last one. |
| `CreateAlarm.onCreate` | Editing an alarm set shows the start time in the end time field. |
| `CreateAlarm.saveAlarm` | Crashes if the sound or interval is empty. |
| `timePickerFragment.onTimeSet` | Ignores the first time the user picks. This worked around old Android versions that reported it twice. |
| `AlarmScreen.onCreate` | Reads the alarm's ID where it should read the name, so no name is shown. |

The last code commit is titled "Resolved several bugs, Alarm activities won't start", so ringing may never have worked reliably.

## What to carry forward

- The phase 4 screen layout and colours, which came out of user testing
- The day-of-week and name fields as they appear in the list
- The app icon, if it is still wanted
