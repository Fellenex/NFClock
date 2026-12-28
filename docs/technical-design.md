# Technical design

How NFClock will be built to meet the [requirements](requirements.md). It uses the terms and rules from the [domain model](domain-model.md).

## Contents

- [Approach](#approach)
- [Structure](#structure)
  - [What the engine needs from Android](#what-the-engine-needs-from-android)
  - [How screens stay up to date](#how-screens-stay-up-to-date)
  - [Reading and writing tags](#reading-and-writing-tags)
  - [Decisions kept out of Android classes](#decisions-kept-out-of-android-classes)
- [Technology](#technology)
- [Data](#data)
- [Scheduling](#scheduling)
  - [The reconcile function](#the-reconcile-function)
  - [Requests from the user](#requests-from-the-user)
  - [Alarm times](#alarm-times)
  - [Clock and time zone changes](#clock-and-time-zone-changes)
  - [Android alarms](#android-alarms)
  - [Saving changes](#saving-changes)
- [Ringing](#ringing)
  - [Silencing](#silencing)
- [NFC tags](#nfc-tags)
- [Screens](#screens)
- [Permissions](#permissions)
- [Testing](#testing)
- [Risks](#risks)
- [Build order](#build-order)

## Approach

Three ideas shape everything else:

1. **Every decision is made in plain Kotlin with no Android code.** The rules for ringing, snoozing, overlaps and midnight are where the 2015 app went wrong, so they need fast, thorough tests.
2. **One function decides what should be happening now.** Every trigger calls it: an alarm firing, a button press, a restart or a clock change. Recovery uses the same function instead of separate code.
3. **Everything needed to ring is stored where it can be read before the first unlock.** That includes the sound files, the receivers, the service and the ringing screen.

## Structure

Two Gradle modules:

- **`:domain`** decides what should happen. It is a pure Kotlin library that cannot use Android classes, so the compiler keeps idea 1 true.
- **`:app`** is everything that touches Android: screens, storage, sound, NFC and alarms.

The layers run from top to bottom. Arrows show what calls what, and a ball in a socket is an interface.

![Structure of the app in four layers: entry points, business logic, Android access, and Android and storage](structure.drawio.svg)

To change the diagram, open `docs/structure.drawio.svg` in [draw.io](https://app.diagrams.net) and save it in the same format.

- **Colours show the module.** Blue is `:app`, green is `:domain`, and grey is not ours.
- **Boxes are our classes.** That includes `RingingService`, `RingingActivity` and the two receivers, although Android creates those four.
- **Interfaces use UML's ball and socket.** The ball belongs to the class that provides the interface, and the socket to the class that uses it. `TagReader` has two sockets because two classes use it.
- **Dashed outlines** are parts of Android, or storage.
- **Orange arrows** go back up the layers. They are how ringing starts: `AlarmManager` wakes `AlarmReceiver` when an alarm is due, and `RingingService` opens `RingingActivity`. The [ringing sequence](#ringing) shows the order.

| Part | Job |
|---|---|
| `AlarmRules` | Pure functions: when a set next rings, session changes and overlaps. Each `AlarmSet` works out its own start times and says what is wrong with it. |
| `MathPuzzle` | Checks each answer and gives the next question. Screens use it directly. |
| `AlarmEngine` | Runs the rules and has the result carried out. Screens and receivers go through it to read or change alarm sets and sessions. Handles one request at a time. |
| `AlarmReceiver` | Runs when an alarm that we set is due. Keeps the phone awake and calls the engine, so that ringing can start. |
| `SystemEventReceiver` | Runs when Android announces a restart, an app update, a clock or time zone change, or that exact alarms are now allowed. Tells the engine to check again, and whether the clock was changed. |
| `RingingService` | A foreground service that plays, vibrates and shows the notification while ringing |
| `RingingActivity` | The screen over the lock screen |
| `PhoneSettingsReader` | Reads the phone's settings that could stop alarms, and knows where the user can change them. `RingingService` also asks it whether Do Not Disturb is silencing the alarm. |
| `NfcTagAccess` | Reads and writes tags. Provides two interfaces, `TagReader` and `TagWriter`. |

### What the engine needs from Android

The engine decides, for example, that a "missed alarm" notification is needed. Showing it takes Android's `NotificationManager`, which `:domain` cannot use. So `:domain` says what it needs in an interface, and a class in `:app` does it. There are five:

| Interface, in `:domain` | Job | Implemented by, in `:app` |
|---|---|---|
| `AlarmRepository` | Loads and saves alarm sets, sessions and the last trusted clock. Only the engine uses it. | `AlarmRepositoryImpl`, using `AlarmDao` |
| `AlarmScheduler` | Sets and cancels alarms | `SystemAlarmScheduler`, using `AlarmManager` |
| `AlarmRinger` | Starts and stops ringing | `ServiceAlarmRinger`, which starts `RingingService`. The service stops itself when nothing should be ringing. |
| `AlarmNotifier` | Shows "missed alarm" notifications | `SystemAlarmNotifier`, using `NotificationManager` |
| `ClockReader` | Reads the time, time since the phone started, boot count and time zone | `SystemClockReader`, using `System`, `SystemClock` and `Settings.Global` |

`AlarmRepositoryImpl` is named after its data, not its database. Only `AlarmDao` and the classes around it know that the data is in Room.

Each interface has only one implementation in the app. They exist so that the engine can stay in `:domain`, and so that tests can use simple stand-ins.

Tags, sounds and settings have repositories of their own. Screens use those directly, because they are simple lists with almost no rules. The few they have are [plain functions in `:domain`](#decisions-kept-out-of-android-classes).

Screens, receivers and the inside of `RingingService` are not wrapped. They are Android code by nature, so a wrapper would not make them easier to test.

### How screens stay up to date

Screens get everything about alarms from `AlarmEngine`, never from `AlarmRepository`. The engine provides a Kotlin `Flow` with the alarm sets, when each one next rings, and the session in progress. Nothing polls: the engine sends a new value when something changes, and any open screen redraws.

Going through the engine matters for two reasons:

- "When does this next ring?" is a rule, so it is worked out in one place and not on each screen.
- If a save fails, the engine carries on with the state it has in memory. The database would still hold the old one.

### Reading and writing tags

One class, `NfcTagAccess`, does both. Registering a tag reads it first, writes to it, then reads it back, so two classes would share almost everything. It provides two interfaces:

| Interface | Job | Used by |
|---|---|---|
| `TagReader` | Reads a tag and returns its code, to register a tag, silence an alarm or skip early | Main screens, `RingingActivity` |
| `TagWriter` | Writes the app's code to a tag, when registering | Main screens |

`RingingActivity` is only given `TagReader`, so the ringing screen cannot overwrite a tag by mistake. Tests can use stand-ins for both, which matters because the emulator has no NFC. Both interfaces are in `:app`, because only screens use them.

### Decisions kept out of Android classes

Some classes in `:app` need an answer that has nothing to do with Android. `:domain` gives it, as a plain function.

| Class | What `:domain` decides | What the class does |
|---|---|---|
| `RingingService` | Which sound to play, how loudly, and whether to vibrate, including during a phone call | Plays, vibrates and notices the call |
| `NfcTagAccess` | Whether a tag is the right one, and the format of its code | Talks to the NFC hardware |
| Tag and sound repositories | Whether a tag may be removed, and which sound copies are no longer needed | Changes the database and files |
| Home screen | Which settings restrict alarms, for the warning card, and what to say about the next alarm | Checks permissions and draws the screen |

## Technology

| Need | Choice | Why |
|---|---|---|
| Screens | Jetpack Compose with Material 3 | Android's current standard for Kotlin |
| Storage | Room 3, Google's library for working with an SQLite database | Checked queries, and links between tables stop a tag in use from being removed |
| Dates and times | `java.time` | Built in from Android 8.0, our minimum |
| Background work | Kotlin coroutines | Standard for Kotlin, and usable in `:domain` because they do not depend on Android |
| Wiring | One hand-written `AppContainer` class | The app is too small to need a dependency injection library |
| Settings | A one-row table in Room | Avoids a second storage system |

The app targets API 36, which [Google Play requires](https://developer.android.com/google/play/requirements/target-sdk) for new apps. It is compiled against a newer SDK, because the Compose libraries need one, but that does not change how it behaves. Exact library versions are pinned in step 1 of the [build order](#build-order).

## Data

Everything is in [device-protected storage](https://developer.android.com/privacy-and-security/direct-boot), which is readable after a restart and before the first unlock.

| Table | Columns |
|---|---|
| `alarm_set` | id, name, enabled, active_from, mode, start_time, end_time, interval_minutes, days, vibrate, silencing_style, puzzle_level, tag_id |
| `alarm_set_sound` | alarm_set_id, position, sound_id |
| `sound` | id, title, file_name |
| `tag` | id, name, code |
| `session` | alarm_set_id, date, scheduled_start, state, first_alarm_at, alarm_number, alarm_due_at, snoozed_until, ended_at, clock_offset, boot_count |
| `last_trusted_clock` | time, clock_offset, boot_count, time_zone |
| `settings` | clock_style, vibration_pattern, default_sound_id |

- `interval_minutes` is the snooze interval in Classic mode and the gap in Marathon mode.
- `days` with nothing selected means every day.
- `session` holds one run of an alarm set. `date` is the day the set starts. Its key is the alarm set plus `scheduled_start`, because a date can come round twice for a traveller.
- `last_trusted_clock` is a single row, updated by `reconcile()`. `clock_offset` is the clock time minus the time since the phone started, so it changes only when someone or something changes the clock. It is only compared within one `boot_count`.
- `active_from` is when the set was last switched on or had its schedule changed. Start times before it are ignored. Without it, saving an 08:00 to 09:00 set at 08:30 would make it ring at once.
- Every moment, such as `active_from` and all the session times, is stored as a fixed instant, not a local time. Only an alarm set's own start and end are local times.

| Session column | Meaning |
|---|---|
| `scheduled_start` | When the set was due to start. Never changes. |
| `state` | One of the states in the domain model, or `passed`: the whole window went by without ringing |
| `first_alarm_at` | The time that alarm 1 counts from. Later alarms are fixed intervals after it. Empty if the session never rang. |
| `alarm_due_at` | When the current alarm was due, even if the phone started ringing later. The 10-minute limit counts from here. |
| `ended_at` | What the clock said when the session finished |
| `clock_offset`, `boot_count` | As they were when an active session was last updated |

The `sound`, `tag` and `settings` tables are added in the steps that need them. Until then, `sound_id` is always 1, the bundled sound. The layout of each version of the database is kept in `app/schemas`, so that upgrades can be checked.

In Kotlin, mode and silencing style are sealed types, so a Classic alarm with an end time cannot exist in code.

**Sounds come from two places.** The form lists the phone's built-in alarm sounds with `RingtoneManager`, and opens Android's file picker for the user's own files. Neither needs a permission.

**Sounds are copied into the app when chosen.** If the copy fails, the form says so and the sound is not added. The copy still plays if the original is deleted or moved, or if the phone restarts and has not been unlocked. A copy is deleted when nothing uses it any more. If a copy cannot be played, the app plays its bundled sound.

**Android's automatic backup is switched off.** Backup is out of scope, and a partly restored alarm clock is worse than an empty one.

## Scheduling

### The reconcile function

`AlarmEngine.reconcile()` is idea 2. It compares what the app has stored with what should be happening now, and puts any difference right. It reads the stored state and the current time, then:

1. **Adjusts for clock changes.** If the clock was changed, it moves the active session's times by the same amount. See [clock changes](#clock-and-time-zone-changes).
2. **Moves the current session on.** It works out which alarm should be ringing, or whether the time limit has passed.
3. **Removes sessions left by a wrong clock or time zone**, if either has changed or the phone has restarted since the last run.
4. **Finds the sets that are due.** For each switched-on set, it takes the most recent start time. The set is due if that is not before `active_from` and it has no session yet. If its whole window has already passed, for example because the phone was off, it is recorded as `passed`, with a "missed alarm" notification.
5. **Settles overlaps.** It takes the due sets in order of start time, then of creation, and compares each with the session in progress. At most one session is left active. This order also decides ties after a restart.
6. **Saves** the result.
7. **Sets the next alarms** with Android.
8. **Starts or stops** `RingingService`. If the service should be running and is not, this starts it again.

Steps 1 to 5 are `AlarmRules.catchUp()`, which only works out the new state. The engine does the rest.

Alarms are set before the service is touched, so a failure to start the service cannot lose them. If saving fails, for example because storage is full, steps 7 and 8 still run. The engine keeps the new state in memory and tries to save it again the next time it runs.

Running it twice at the same moment changes nothing the second time. It runs when:

- an alarm fires
- the user saves, switches, deletes, skips, snoozes or silences
- the phone restarts, or the app is updated
- the clock or time zone changes
- the exact alarm permission is granted
- the app opens

**There is no separate handler for each event.** An event mostly means "check again". The one detail it carries is whether the clock was just changed. Android can stop the app, hold back the restart broadcast or cancel alarms without saying so, and because `reconcile()` starts from the stored state, the next event of any kind puts things right.

### Requests from the user

Every request names the alarm set and session it is for. The engine runs steps 1 to 5 first, then refuses the request if that session is no longer the right one. This covers three close calls:

- A tap meant for one alarm cannot silence another that has just taken over.
- A skip completed a second after the start time does not skip tomorrow.
- A save in the same second as the start time does not cancel today's alarm.

### Alarm times

- The start is a local time on a date. The gap from start to end is counted in clock minutes, and alarms fall at fixed intervals after the start. Alarm times are fixed once the set starts, so a daylight saving change during a set does not add or remove alarms.
- If the start time does not exist that day because the clocks went forward, the alarm rings at the equivalent time after the change. If it happens twice, it rings the first time.

### Clock and time zone changes

`catchUp()` compares the clock and time zone with `last_trusted_clock`. Clock differences under 2 seconds are ignored.

- **An active session ignores changes.** It runs on elapsed time. If the clock was changed since the session was last updated, and the phone has not restarted, the session's times move by the same amount. Moving the clock forward therefore cannot end an alarm early.
- **After a finished session, the same set does not ring again for that date**, unless the two start times are more than 12 hours apart. The exception covers flights across the date line, where the same date comes round twice.
- **If the clock is behind `active_from`**, it has been set back since the save, so `active_from` is ignored.
- **A window that passed because the clock or zone changed** is recorded without a "missed alarm" notification.

Some finished sessions are then removed, so that they cannot block an alarm that is still to come. "Start" and "window" here are worked out again in the current time zone.

| Finished session | Removed when |
|---|---|
| `passed` | Its window is no longer over. For example, the phone briefly picked up a neighbouring country's time zone. |
| Missed, or superseded before it rang | Its start is ahead again |
| Skipped | The clock was set back, and its start is more than 4 hours ahead |
| Any other | The clock was set back, and its start is ahead again. The time zone changing is not enough, so flying west does not repeat an alarm the user has silenced. |

Where these rules have to guess, they prefer an unwanted ring to a missed one.

**A clock that is wrong after a restart.** A phone whose battery died can start with a clock that is months behind until the network corrects it. If the clock is behind `last_trusted_clock` after a restart, it is not trusted until it catches up or is changed. Until then:

- An alarm that was ringing or snoozed before the restart rings at once, for up to 10 minutes from the restart. Its stored times are left alone, so it continues correctly once the clock is right. Snoozing it makes it an ordinary session again.
- Otherwise, sets still ring by the clock as it stands.
- No passed window is recorded, no session is removed by the table above, and `last_trusted_clock` is not updated.
- A finished session does not block a set if its `ended_at` is ahead of the clock. The new session replaces it. This covers a clock that ran fast and was corrected during the restart.

### Android alarms

Only two alarms are ever set with Android. Setting one again replaces the old one, so none can be left behind.

| Alarm | Android call | Purpose |
|---|---|---|
| Next ring | `setAlarmClock` | The earliest upcoming start, Marathon alarm or snooze end. It also shows the alarm icon in the status bar. |
| Check | `setExactAndAllowWhileIdle` | While ringing, runs `reconcile()` after one minute or at the time limit, whichever is sooner |

**The check alarm brings ringing back.** If the app crashes or is stopped while ringing, the next check restarts it within about a minute. `AlarmReceiver` also sets a check before it does anything else, which covers a crash partway through `reconcile()`. The service also runs `reconcile()` itself at the time each check is due, in case Android delivers the alarm late.

On Android 12 and 12L, the user can take away the exact alarm permission. Android then stops the app and cancels its alarms without telling it. Without the permission, Android allows only inexact alarms, and those [may not start a foreground service](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start).

The home screen then warns that alarms will not work, with a link to the setting. As a backup, the scheduler sets an inexact alarm. If the service cannot start, `ServiceAlarmRinger` posts a full-screen notification that plays the alarm sound itself. Android 13 and later are not affected, because users cannot switch off `USE_EXACT_ALARM`.

`setAlarmClock` [works while the phone is idle and may start a foreground service](https://developer.android.com/reference/android/app/AlarmManager).

### Saving changes

- Changes to a set that is ringing or snoozed are refused by the engine, not only hidden on screen.
- Changing a set's mode, times, interval or days, or switching it on, clears its finished sessions. A set moved to later today still rings today. This also undoes a skip. Changing only its name, sounds, vibration or silencing style does not.
- While a session is active, the engine refuses to save or switch on a set that would take over from it. Otherwise, a user could end an NFC alarm by creating a longer one with a screen tap.
- Skipping stores a finished session for the coming date.

## Ringing

```mermaid
%%{init: {'theme': 'default', 'themeVariables': {'lineColor': '#768390', 'signalColor': '#768390', 'signalTextColor': '#768390', 'actorLineColor': '#768390'}}}%%
sequenceDiagram
    participant A as AlarmManager
    participant R as AlarmReceiver
    participant E as AlarmEngine
    participant S as RingingService
    participant V as RingingActivity
    A->>R: Next ring is due
    R->>E: reconcile()
    E->>S: Start, with alarm number and sound
    S->>S: Show notification
    S->>V: Open over the lock screen
    S->>S: Play and vibrate
    V->>E: Silencing action completed
    E->>E: reconcile()
    E->>S: Stop
```

- **Starting:** the service shows its notification first, then plays. The notification is marked for immediate display, because Android 12 and later can otherwise [hold it back for 10 seconds](https://developer.android.com/about/versions/12/behavior-changes-all), and the ringing screen with it.
- **Staying awake:** `AlarmReceiver` takes a wake lock and the service holds it until ringing stops. The ringing screen keeps the display on, so the phone does not lock again on the way to the tag.
- **Sound:** looped through the alarm volume. The volume buttons work as normal.
- **Opening the screen:** the notification carries a full-screen alert. Android opens it only when the phone is locked or its screen is off. Otherwise, or if the user has turned full-screen alerts off, it shows an ordinary alert that opens the screen when tapped.
- **Turning the display on again:** Android opens the full-screen alert only for a new notification, not an updated one. Each alarm, including each ring after a snooze, therefore uses a new notification ID.
- **Getting back to the screen:** ringing carries on if the user leaves, because the service owns the sound. Opening NFClock during an active session goes straight to the ringing screen. Android 14 and later [let the user swipe the notification away](https://developer.android.com/about/versions/14/behavior-changes-all), so the service puts it back.
- **While snoozed:** the service stops and an ordinary notification stays, showing when the alarm rings again. Tapping it opens the ringing screen, where the alarm can be silenced.
- **Other audio:** NFClock asks other apps to pause and keeps ringing even if one takes over the sound.
- **Phone calls:** during a call, the alarm vibrates and plays quietly, returning to full volume when the call ends. It vibrates even if vibration is off for that alarm set, so it is not missed. The service detects calls from the phone's [audio mode](https://developer.android.com/reference/android/media/AudioManager#getMode()), which needs no permission.
- **Service type:** `systemExempted`, which is [open to apps holding an exact alarm permission](https://developer.android.com/develop/background-work/services/fgs/service-types).

### Silencing

| Style | How it works |
|---|---|
| Screen tap | One button |
| Math puzzle | Three questions. Easy: `7 + 8`. Medium: `47 + 38`. Hard: `17 × 6`. A wrong answer replaces that question and keeps progress. |
| NFC tap | If the phone is locked, an "Unlock" button opens the PIN screen. Tag reading works once it is unlocked. |
| Emergency stop | NFC only. Hold a button for 30 seconds, then type the sentence shown. Letting go early restarts the hold. Capitals and punctuation are ignored. If an accessibility tool such as TalkBack or Switch Access is on, a single press also starts the 30 seconds, and another cancels it. |

Puzzle and emergency stop progress belongs to the session. It carries on when the next Marathon alarm takes over or the screen is rebuilt, and starts again only if the app is stopped.

Skipping a set early uses the same screens, without the emergency stop.

## NFC tags

NFClock writes one [NDEF](https://developer.android.com/develop/connectivity/nfc/nfc) record to the tag, of its own type `io.github.fellenex.nfclock:tag`, holding a random 8-byte code. That keeps the whole record to 41 bytes, which fits the smallest common tags (48 bytes). The same code is stored with the tag's name.

**Registering a tag:**

1. Scan the tag. If it is blank and unformatted, format it. If it cannot be written to or is too small, say so and stop.
2. If its code is already registered on this phone, show its name and stop.
3. If it has an NFClock code that this phone does not know, keep that code, ask for a name and save it. The tag is not rewritten. This lets two phones share a tag, and brings tags back after a reinstall.
4. If it holds anything else, ask before overwriting, then ask for the tag again. Repeat steps 1 to 3 on the tag that is scanned, in case it is a different one.
5. Write the code, read it back to check, and save the tag with its name. If the tag was moved away too soon, say so and start again.

**Silencing:** the app reads the tag and compares its code with the one stored for that alarm set. Anything else is a wrong tag. After the right tag is read, the app tells Android to ignore it until it is moved away, so that no other app opens.

Both use Android's reader mode, which stops other apps reacting to the tag while NFClock is open. The code is not a secret, and someone could copy a tag. That is acceptable, because the only person inconvenienced is the owner.

## Screens

`MainActivity` holds Home, Edit, Tags and Settings. `RingingActivity` is separate because it has to appear over the lock screen, and nothing else should.

Home also shows a warning card when something would stop alarms from working. The same checks run when a set is saved.

| Check | Android versions |
|---|---|
| Notifications allowed, and alarm notifications not set to silent | All. Android 13 and later ask the user first. |
| Full-screen alerts allowed | 14 and later |
| Exact alarms allowed | 12 and 12L |
| Background battery use not "Restricted" | 9 and later |
| Do Not Disturb not set to silence alarms | All |
| NFC switched on, if a set needs it | All |

Android reports only the Do Not Disturb rules in force right now, through `getCurrentInterruptionFilter` and, from Android 11, `getConsolidatedNotificationPolicy`. A schedule that starts later cannot be detected. The app therefore checks again when an alarm rings, and says so in the "missed alarm" notification if the sound was blocked.

## Permissions

| Permission | Reason |
|---|---|
| `USE_EXACT_ALARM` | Exact alarms on Android 13 and later |
| `SCHEDULE_EXACT_ALARM`, up to Android 12L | Exact alarms on Android 12 |
| `USE_FULL_SCREEN_INTENT` | The ringing screen |
| `POST_NOTIFICATIONS` | The alarm and missed alarm notifications |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` | Ringing |
| `RECEIVE_BOOT_COMPLETED` | Restoring alarms after a restart |
| `WAKE_LOCK`, `VIBRATE`, `NFC` | Ringing and tags |

There is no internet permission.

Google's [reference page](https://developer.android.com/reference/android/app/AlarmManager) names only `SCHEDULE_EXACT_ALARM` for `setAlarmClock`. `USE_EXACT_ALARM` alone was enough in tests on Android 13 and 16 emulators.

## Testing

| What | How |
|---|---|
| Rules | Unit tests with a pretend clock, so nothing waits. Every table and worked example in the domain model becomes a test, plus daylight saving, restarts, clock changes, a wrong clock after a restart, travel, and requests that arrive just as an alarm starts. |
| Problems nobody thought of | Random timelines, run by hand with `task test:explore` and not by the automated checks. They check that no alarm is lost, no session gets stuck, and a second `catchUp()` changes nothing. The seeds come from the current time, so every run is different, and a failure names its seed. Anything found becomes a unit test. |
| Engine | Unit tests in `:domain`, with stand-ins for its five interfaces |
| Repositories | Tests with a real Room database |
| Creating alarms on screen, and ringing over the lock screen | Automated tests on the emulator from `task emulator` |
| Restarts, clock changes, and the app being killed while ringing | By hand on the emulator with `adb`, because each of them also stops or upsets the test itself |
| Screens that use tags | Automated tests on the emulator, with stand-ins for `TagReader` and `TagWriter` |
| Sound, vibration, phone calls, real tags, and changes made by manufacturers | By hand on real phones, from [this list](real-phone-tests.md), because the emulator cannot show them |

**Different values for testing.** `DomainConfig` holds the values that can be tuned, in two parts. `AlarmConfig` has the times that `AlarmRules` works with, such as how long an alarm rings (10 minutes), how early it can be skipped (4 hours) and how often ringing is checked (1 minute). `PuzzleConfig` has the number of questions in a puzzle and how hard they are. `AppConfig` adds the values that only `:app` uses, such as how long each vibration lasts. Tests pass in others: the device tests run the app through `DeviceTestApplication`, where an alarm rings for 15 seconds. The app itself always uses the defaults.

New tasks in `Taskfile.yml`: `build`, `test`, `test:explore`, `test:device`, `lint` and `install`.

## Risks

| Risk | Plan |
|---|---|
| Some manufacturers stop background apps aggressively, which can block alarms. | `setAlarmClock` is the strongest option Android offers. Test on at least one Samsung phone. |
| Do Not Disturb can [mute alarms completely](https://developer.android.com/reference/android/app/NotificationManager#INTERRUPTION_FILTER_NONE). | An app cannot override "Total silence", so the home screen warns about it. It cannot warn about a schedule that has not started yet. |
| "Restricted" battery use [blocks the restart broadcast](https://developer.android.com/topic/performance/background-optimization), so alarms are not restored after a restart. On Android 9 to 13 it can also block ringing. | The home screen warns about it. |
| Google documents no Play Console declaration for the `systemExempted` service type. | Check during release preparation. `mediaPlayback` is the fallback, but [cannot start from the restart broadcast](https://developer.android.com/develop/background-work/services/fgs/service-types) on Android 15 and later. |
| Google Play must approve the exact alarm and full-screen alert permissions. | Both [list alarm apps as an accepted use](https://support.google.com/googleplay/android-developer/answer/16558241). |
| Samsung phones have their own setting for reading tags, separate from NFC being on. | Test it on a Samsung phone in step 5. If it stops tags from being read, detect it where Android allows and explain it on the ringing screen. |
| Tag reading while locked may differ by manufacturer. | The unlock step works either way. See [the finding](requirements.md#reading-tags-on-a-locked-phone). |

**Ways around an alarm that an app cannot prevent:** turning the phone off, force-stopping or uninstalling the app, clearing its data, turning the volume down, and switching on Total silence. A user can also save a longer screen-tap alarm that starts just after a Classic NFC alarm is due to finish, then snooze until it takes over. That is accepted, because Classic can be snoozed without limit anyway. If the phone is turned back on while the set is still in progress, it rings again. After a force stop, Android runs nothing from the app until the user opens it.

Android 13 and later also have a [Stop button for running apps](https://developer.android.com/develop/background-work/services/fgs/handle-user-stopping) in the notification shade. It silences the alarm for up to a minute, until the check alarm brings it back.

## Build order

Each step is one pull request that leaves the app working.

| Step | Contents | Requirements |
|---|---|---|
| 1. Project | Remove the 2015 code, which stays in git history. Add both modules, an empty home screen, the new tasks and automated checks on pull requests. | TECH-1, TECH-2, TECH-4, TECH-5 |
| 2. Rules | Scheduling rules, validation and math puzzles in `:domain`, with tests | SET-3 to SET-9, SET-14, SIL-9 |
| 3. A basic alarm clock | Engine and its five interfaces, database, service and ringing screen. Home and a form for Classic alarms with screen tap. Restarts, overlaps, missed alarms and warnings. | SET-1, SET-2, SET-10, SET-11, SET-13, UI-1, UI-2, RING-1, RING-5, RING-6, RING-8 to RING-12, SIL-1, SIL-2, SIL-8, SIL-13, SIL-14, REL-1 to REL-3, REL-5 |
| 4. Marathon, snooze and sounds | The rest of the form, choosing sounds, snoozing and Marathon sets | SET-12, UI-4, RING-2 to RING-4, RING-7, SIL-10, REL-4 |
| 5. NFC | Tags screen, writing tags, silencing by tag, emergency stop | TAG-1 to TAG-8, SIL-3, SIL-4, SIL-6, SIL-7, SIL-12, SIL-15 |
| 6. Remaining features | Math puzzle, skipping early, Settings | SIL-5, SIL-11, UI-3, UI-5 |
| 7. Release | Icon, store listing, policy forms, checks on real phones | TECH-3 |

Until step 6, new alarm sets start with the bundled sound. Silencing styles appear in the form as they are built, and each one must meet SIL-13 (working on the lock screen, except NFC) when it is added.

After step 3 the app is a basic alarm clock, and after step 4 a full one. After step 5 it does what NFClock is for.
