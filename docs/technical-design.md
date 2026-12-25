# Technical design

How NFClock will be built to meet the [requirements](requirements.md). It uses the terms and rules from the [domain model](domain-model.md).

## Approach

Three ideas shape everything else:

1. **The scheduling rules are plain Kotlin with no Android code.** The rules for ringing, snoozing, overlaps and midnight are where the 2015 app went wrong, so they need fast, thorough tests.
2. **One function decides what should be happening now.** Every trigger calls it: an alarm firing, a button press, a restart or a clock change. There is no separate recovery code to get wrong.
3. **Everything needed to ring is stored where it can be read before the first unlock.** That includes the sound files.

## Structure

Two Gradle modules:

- **`:domain`** is a pure Kotlin library. It cannot use Android classes, which keeps idea 1 true.
- **`:app`** is everything else.

```mermaid
flowchart TD
    subgraph app[":app"]
        UI["Main screens<br/>home, edit, tags, settings"]
        RA["RingingActivity"]
        RCV["Receivers<br/>AlarmReceiver, restart, clock change"]
        ENG["AlarmEngine"]
        SVC["RingingService<br/>sound, vibration, notification"]
        SCH["AlarmScheduler"]
        DB[("Room database<br/>and sound files")]
        TR["TagReader"]
        TW["TagWriter"]
    end
    subgraph domain[":domain"]
        RULES["AlarmRules"]
    end
    subgraph android["Android"]
        AM["AlarmManager"]
    end
    UI --> ENG
    UI --> TR
    UI --> TW
    RA --> ENG
    RA --> TR
    RCV --> ENG
    ENG --> RULES
    ENG --> DB
    ENG --> SCH
    ENG --> SVC
    SCH -- "sets alarms" --> AM
    AM -. "fires later" .-> RCV
    SVC -. "opens" .-> RA
```

| Part | Job |
|---|---|
| `AlarmRules` | Pure functions: alarm times, next occurrence, session changes, overlaps, validation, puzzles |
| `AlarmEngine` | The only code that changes alarm sets or sessions. Handles one request at a time. |
| `AlarmScheduler` | Sets and cancels alarms with Android's `AlarmManager` |
| `RingingService` | A foreground service that plays, vibrates and shows the notification while ringing |
| `RingingActivity` | The screen over the lock screen |
| `TagReader` | Reads a tag and returns its code. Used to register a tag, to silence an alarm and to skip early. |
| `TagWriter` | Writes the app's code to a tag. Used only when registering. |

## Technology

| Need | Choice | Why |
|---|---|---|
| Screens | Jetpack Compose with Material 3 | Android's current standard for Kotlin |
| Storage | Room 3 | Checked queries, and links between tables stop a tag in use from being removed |
| Dates and times | `java.time` | Built in from Android 8.0, our minimum |
| Background work | Kotlin coroutines | Standard for Kotlin |
| Wiring | One hand-written `AppContainer` class | The app is too small to need a dependency injection library |
| Settings | A one-row table in Room | Avoids a second storage system |

The app targets API 36, which [Google Play requires](https://developer.android.com/google/play/requirements/target-sdk) for new apps. Exact library versions are pinned in step 1 of the [build order](#build-order).

## Data

Everything is in [device-protected storage](https://developer.android.com/privacy-and-security/direct-boot), which is readable after a restart and before the first unlock.

| Table | Columns |
|---|---|
| `alarm_set` | id, name, enabled, active_from, mode, start_time, end_time, interval_minutes, days, vibrate, silencing_style, puzzle_level, tag_id |
| `alarm_set_sound` | alarm_set_id, position, sound_id |
| `sound` | id, title, file_name |
| `tag` | id, name, code |
| `session` | alarm_set_id, date, state, started_at, alarm_number, ring_started_at, snoozed_until |
| `settings` | clock_style, vibration_pattern, default_sound_id |

- `interval_minutes` is the snooze interval in Classic mode and the gap in Marathon mode.
- `days` with nothing selected means every day.
- `session` has at most one row per alarm set and date. The date is the day the set starts.
- `active_from` is when the set was last saved or switched on. Start times before it are ignored. Without it, saving an 08:00 to 09:00 set at 08:30 would make it ring at once.
- In Kotlin, mode and silencing style are sealed types, so a Classic alarm with an end time cannot exist in code.

**Sounds are copied into the app when chosen.** The copy still plays if the original is deleted or moved, or if the phone restarts and has not been unlocked. A copy is deleted when nothing uses it any more. If a copy cannot be played, the app plays its bundled sound.

**Android's automatic backup is switched off.** Backup is out of scope, and a partly restored alarm clock is worse than an empty one.

## Scheduling

### The sync function

`AlarmEngine.sync()` is idea 2. It reads the stored state and the current time, then:

1. **Moves the current session on.** It works out which alarm should be ringing, or whether the time limit has passed.
2. **Starts any set that is due.** For each switched-on set, it takes the most recent start time. If that is not before `active_from` and has no session yet, the set is due. If its whole window has already passed, for example because the phone was off, it is recorded as missed.
3. **Settles overlaps**, so at most one session is active. If two sets start in the same minute and would finish together, the one created first rings.
4. **Saves** the result.
5. **Applies** it: starts or stops `RingingService`, and sets the next alarms.

Running it twice at the same moment changes nothing the second time. It runs when:

- an alarm fires
- the user saves, switches, deletes, skips, snoozes or silences
- the phone restarts, or the app is updated
- the clock or time zone changes
- the exact alarm permission changes
- the app opens

### Alarm times

- The start is a local time on a date. The gap from start to end is counted in clock minutes, and alarms fall at fixed intervals after the start. A daylight saving change during a set therefore does not add or remove alarms.
- If the start time does not exist that day because the clocks went forward, the alarm rings at the equivalent time after the change. If it happens twice, it rings the first time.
- If the clock is set back to before `active_from`, `active_from` moves to the new current time, so the alarm still rings.
- A finished session for a date is not repeated if the clock is set back.
- If the clock is set back while an alarm is ringing, it keeps ringing and its 10 minutes start again.

### Android alarms

Only two alarms are ever set with Android. Setting one again replaces the old one, so none can be left behind.

| Alarm | Android call | Purpose |
|---|---|---|
| Next ring | `setAlarmClock` | The earliest upcoming start, Marathon alarm or snooze end. It also shows the alarm icon in the status bar. |
| Time limit | `setExactAndAllowWhileIdle` | Ends an unanswered alarm after 10 minutes |

`setAlarmClock` [works while the phone is idle and may start a foreground service](https://developer.android.com/reference/android/app/AlarmManager).

### Saving changes

- Changes to a set that is ringing or snoozed are refused by the engine, not only hidden on screen.
- Saving or switching on a set clears its finished sessions, so a set moved to later today still rings today. This also undoes a skip.
- Skipping stores a finished session for the coming date.

## Ringing

```mermaid
sequenceDiagram
    participant A as AlarmManager
    participant R as AlarmReceiver
    participant E as AlarmEngine
    participant S as RingingService
    participant V as RingingActivity
    A->>R: Next ring is due
    R->>E: sync()
    E->>S: Start, with alarm number and sound
    S->>S: Play, vibrate, show notification
    S->>V: Open over the lock screen
    V->>E: Silencing action completed
    E->>E: sync()
    E->>S: Stop
```

- **Staying awake:** the receiver takes a wake lock and the service holds it until ringing stops.
- **Sound:** looped through the alarm volume. The volume buttons work as normal.
- **Opening the screen:** the notification carries a full-screen alert. If the user has turned those off, it appears as an ordinary alert that opens the screen when tapped.
- **Leaving the screen:** ringing carries on, because the service owns the sound. The notification leads back.
- **Service type:** `systemExempted`, which is [open to apps holding an exact alarm permission](https://developer.android.com/develop/background-work/services/fgs/service-types).

### Silencing

| Style | How it works |
|---|---|
| Screen tap | One button |
| Math puzzle | Three problems. Easy: `7 + 8`. Medium: `47 + 38`. Hard: `17 × 6`. A wrong answer replaces that problem and keeps progress. |
| NFC tap | If the phone is locked, an "Unlock" button opens the PIN screen. Tag reading works once it is unlocked. |
| Emergency stop | NFC only. Hold a button for 30 seconds, then type the sentence shown. Letting go early restarts the hold. Capitals and punctuation are ignored. |

Skipping a set early uses the same screens, without the emergency stop.

## NFC tags

NFClock writes one [NDEF](https://developer.android.com/develop/connectivity/nfc/nfc) record to the tag, of its own type `io.github.fellenex.nfclock:tag`, holding a random 16-byte code. The same code is stored with the tag's name.

**Registering a tag:**

1. Scan the tag. If it cannot be written to, say so and stop.
2. If it is already registered, show its name and stop.
3. If it holds anything else, ask before overwriting, then ask for the tag again.
4. Write the code, read it back to check, and save the tag with its name.

**Silencing:** the app reads the tag and compares its code with the one stored for that alarm set. Anything else is a wrong tag.

Both use Android's reader mode, which stops other apps reacting to the tag while NFClock is open. The code is not a secret, and someone could copy a tag. That is acceptable, because the only person inconvenienced is the owner.

## Screens

`MainActivity` holds Home, Edit, Tags and Settings. `RingingActivity` is separate because it has to appear over the lock screen, and nothing else should.

Home also shows a warning card when something would stop alarms from working:

| Check | Android versions |
|---|---|
| Notifications allowed | All. Android 13 and later ask the user first. |
| Full-screen alerts allowed | 14 and later |
| Exact alarms allowed | 12 and 12L |
| NFC switched on, if a set needs it | All |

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

Google's [reference page](https://developer.android.com/reference/android/app/AlarmManager) names only `SCHEDULE_EXACT_ALARM` for `setAlarmClock`. `USE_EXACT_ALARM` alone was enough in a trial on an Android 16 emulator, and step 4 tests it on Android 13 as well.

## Testing

| What | How |
|---|---|
| `:domain` rules | Unit tests. Every table and worked example in the domain model becomes a test, plus daylight saving, restarts and clock changes. |
| Engine and database | Tests with a fake clock and a fake scheduler |
| Ringing over the lock screen, restarts | Automated tests on the emulator from `task emulator` |
| NFC | By hand on real phones, because the emulator has no NFC |

New tasks in `Taskfile.yml`: `build`, `test`, `test:device`, `lint` and `install`.

## Risks

| Risk | Plan |
|---|---|
| Some manufacturers stop background apps aggressively, which can block alarms. | `setAlarmClock` is the strongest option Android offers. Test on at least one Samsung phone. |
| Google documents no Play Console declaration for the `systemExempted` service type. | Check during release preparation. `mediaPlayback` is the fallback, but [cannot start from the restart broadcast](https://developer.android.com/develop/background-work/services/fgs/service-types) on Android 15 and later. |
| Google Play must approve the exact alarm and full-screen alert permissions. | Both [list alarm apps as an accepted use](https://support.google.com/googleplay/android-developer/answer/16558241). |
| Tag reading while locked may differ by manufacturer. | The unlock step works either way. See [the finding](requirements.md#reading-tags-on-a-locked-phone). |

**Ways around an alarm that an app cannot prevent:** turning the phone off, force-stopping or uninstalling the app, and turning the volume down. If the phone is turned back on while the set is still in progress, it rings again. After a force stop, Android runs nothing from the app until the user opens it.

## Build order

Each step is one pull request that leaves the app working.

| Step | Contents | Requirements |
|---|---|---|
| 1. Project | Remove the 2015 code, which stays in git history. Add both modules, an empty home screen, the new tasks and automated checks on pull requests. | TECH-1, TECH-2, TECH-4, TECH-5 |
| 2. Rules | All of `:domain`, with tests | SET-3 to SET-9, SET-14, SIL-9 |
| 3. Alarm sets | Database, home, create and edit screens, choosing sounds | SET-1, SET-2, SET-10 to SET-13, UI-1, UI-2, UI-4 |
| 4. Ringing | Engine, scheduler, service, ringing screen, screen tap, snooze, overlaps, missed alarms, restarts, permission warnings | RING-1 to RING-11, SIL-1, SIL-2, SIL-8, SIL-10, SIL-13, REL-1 to REL-5 |
| 5. NFC | Tags screen, writing tags, silencing by tag, emergency stop | TAG-1 to TAG-7, SIL-3, SIL-4, SIL-6, SIL-7, SIL-12 |
| 6. Remaining features | Math puzzle, skipping early, Settings | SIL-5, SIL-11, UI-3, UI-5 |
| 7. Release | Icon, store listing, policy forms, checks on real phones | TECH-3 |

Until step 6, new alarm sets start with the bundled sound. Silencing styles appear in the form as they are built.

After step 4 the app is a usable alarm clock. After step 5 it does what NFClock is for.
