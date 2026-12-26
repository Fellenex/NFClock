# Architectural decisions

How NFClock is built, and why. [technical-design.md](technical-design.md) has the detail. For what the app does, see [product-decisions.md](product-decisions.md).

## Layers

| Decision | Why |
|---|---|
| Two modules: `:domain` decides, `:app` touches Android | The 2015 app failed on scheduling rules. Without Android code, they can be tested in seconds. |
| `AlarmEngine` is in `:domain` | The compiler then stops Android code getting into the business logic |
| `AlarmEngine` acts, `AlarmRules` only calculates | Calculations without side effects are the easiest to test |
| Screens and receivers use `AlarmEngine`, never `AlarmRepository` | Rules apply in one place, and screens are right even if a save fails |
| Screens are sent updates through a Kotlin `Flow` | No polling, and no stale screens |
| Screens use the tag, sound and settings repositories directly | They are simple lists with almost no rules, so a layer between would only pass calls on |
| The engine reaches Android through five interfaces | It can stay in `:domain`, and tests can use stand-ins |
| Screens, receivers and the inside of `RingingService` have no wrappers | They are Android code by nature, so wrapping them would not make them easier to test |
| One `NfcTagAccess` class with two interfaces, `TagReader` and `TagWriter` | Registering a tag both reads and writes. The ringing screen gets only `TagReader`, so it cannot overwrite a tag. |
| `AlarmReceiver` and `SystemEventReceiver` are separate | One handles alarms we set, the other handles Android's announcements |

## Scheduling

| Decision | Why |
|---|---|
| Every event calls the same function, `reconcile()` | Android can drop events without saying so. Starting from the stored state means the next event of any kind puts things right. |
| No event bus | Every event has the same response, so there is nothing to route |
| Only two alarms are set with Android: next ring and check | Setting one replaces the old one, so none are left behind |
| A check runs every minute while ringing | Brings ringing back if the app crashes or is stopped |
| The time is passed to the rules, never read by them | Tests can jump ahead instead of waiting |
| Time limits are passed in as `AlarmLimits` | Testing on a phone can use shorter ones. The released app always uses the defaults. |

## Names

| Decision | Why |
|---|---|
| "Engine", not "Service", for business logic | On Android, a service is a component that runs in the background |
| Interfaces get the plain name, with no `I` prefix | Most code uses the interface, and Kotlin has no prefix convention |
| `AlarmRepositoryImpl`, not `DefaultAlarmRepository` | "Default" reads as "default alarm" |
| Repositories are named after their data, not their database | The database can change without the name becoming wrong |
| `reconcile()` and `catchUp()`, not `sync()` | "Sync" suggests a server. The two names separate acting from calculating. |

## Technology

| Decision | Why |
|---|---|
| Kotlin with Jetpack Compose | Android's current standard |
| Room, on an SQLite database | Queries are checked when the app is built, and a tag in use cannot be removed |
| Storage that is readable before the first unlock | Alarms must ring after an overnight restart |
| A hand-written `AppContainer` connects the classes | The app is too small to need a dependency injection library |
| The Android SDK and emulator run in Docker, with Task commands | Nothing to install but Docker Desktop and Task, and every computer builds the same way |
| draw.io for the structure diagram, Mermaid for simple ones | Mermaid chooses its own layout, which made the structure hard to read |
