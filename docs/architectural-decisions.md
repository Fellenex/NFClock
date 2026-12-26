# Architectural decisions

How NFClock is built, and why. [technical-design.md](technical-design.md) has the detail. For what the app does, see [product-decisions.md](product-decisions.md).

IDs never change. A new decision takes the next free number, whichever table it is in.

## Contents

- [Layers](#layers)
- [Scheduling](#scheduling)
- [Names](#names)
- [Technology](#technology)

## Layers

| ID | Decision | Why |
|---|---|---|
| A1 | Two modules: `:domain` decides, `:app` touches Android | The 2015 app failed on scheduling rules. Without Android code, they can be tested in seconds. |
| A2 | `AlarmEngine` is in `:domain` | The compiler then stops Android code getting into the business logic |
| A3 | `AlarmEngine` acts, `AlarmRules` only calculates | Calculations without side effects are the easiest to test |
| A4 | Screens and receivers use `AlarmEngine`, never `AlarmRepository` | Rules apply in one place, and screens are right even if a save fails |
| A5 | Screens are sent updates through a Kotlin `Flow` | No polling, and no stale screens |
| A6 | Screens use the tag, sound and settings repositories directly | They are simple lists with almost no rules, so a layer between would only pass calls on |
| A7 | The engine reaches Android through five interfaces | It can stay in `:domain`, and tests can use stand-ins |
| A8 | Screens, receivers and the inside of `RingingService` have no wrappers | They are Android code by nature, so wrapping them would not make them easier to test |
| A9 | One `NfcTagAccess` class with two interfaces, `TagReader` and `TagWriter` | Registering a tag both reads and writes. The ringing screen gets only `TagReader`, so it cannot overwrite a tag. |
| A10 | `AlarmReceiver` and `SystemEventReceiver` are separate | One handles alarms we set, the other handles Android's announcements |

## Scheduling

| ID | Decision | Why |
|---|---|---|
| A11 | Every event calls the same function, `reconcile()` | Android can drop events without saying so. Starting from the stored state means the next event of any kind puts things right. |
| A12 | No event bus | Every event has the same response, so there is nothing to route |
| A13 | Only two alarms are set with Android: next ring and check | Setting one replaces the old one, so none are left behind |
| A14 | A check runs every minute while ringing | Brings ringing back if the app crashes or is stopped |
| A15 | The time is passed to the rules, never read by them | Tests can jump ahead instead of waiting |
| A16 | Values that can be tuned are in `DomainConfig`, which holds an `AlarmConfig` and a `PuzzleConfig`. Those two are next to the code that uses them. Each class is passed the part it needs. They are not read from a file such as `.env` | Tests and debug builds can pass in others, and the compiler checks them. A phone has no `.env` to read when the app runs. The released app always uses the defaults. |

## Names

| ID | Decision | Why |
|---|---|---|
| A17 | "Engine", not "Service", for business logic | On Android, a service is a component that runs in the background |
| A18 | Interfaces get the plain name, with no `I` prefix | Most code uses the interface, and Kotlin has no prefix convention |
| A19 | Repository implementations end in `Impl`: `AlarmRepositoryImpl`, not `DefaultAlarmRepository` | "Default" reads as "default alarm" |
| A20 | Repositories are named after their data, not their database | The database can change without the name becoming wrong |
| A21 | `reconcile()` and `catchUp()`, not `sync()` | "Sync" suggests a server. The two names separate acting from calculating. |
| A28 | Source folders leave out the package prefix that a whole module shares: `domain/src/main/kotlin/alarms/AlarmRules.kt` is in the package `io.github.fellenex.nfclock.domain.alarms` | The path would only repeat the module's name, five folders deep. Kotlin does not need folders to match packages. |
| A29 | Source files are grouped by subject (`alarms`, `mathPuzzles`, `clock`), then by kind (`data`) | Most of the code is data classes, so one `data` folder for everything would say little about what is in it |

## Technology

| ID | Decision | Why |
|---|---|---|
| A22 | Kotlin with Jetpack Compose | Android's current standard |
| A23 | Room, on an SQLite database | Queries are checked when the app is built, and a tag in use cannot be removed |
| A24 | Storage that is readable before the first unlock | Alarms must ring after an overnight restart |
| A25 | A hand-written `AppContainer` connects the classes | The app is too small to need a dependency injection library |
| A30 | `:domain` is compiled for Java 8 | Android 8 has only the Java 8 parts of `java.time`. The compiler now refuses newer calls, which would crash on older phones. |
| A26 | The Android SDK and emulator run in Docker, with Task commands | Nothing to install but Docker Desktop and Task, and every computer builds the same way |
| A27 | draw.io for the structure diagram, Mermaid for simple ones | Mermaid chooses its own layout, which made the structure hard to read |
