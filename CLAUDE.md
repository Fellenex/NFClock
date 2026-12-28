# Conventions

How to work in this repo.

## Where to write things down

Each rule has one home, and none goes in local memory:

- **[architectural-decisions.md](docs/architectural-decisions.md)** holds how NFClock is built, and why. Use it if someone might ask "why is it like this?" or want to reopen the choice. It includes the rules for naming classes and choosing a diagram tool.
- **[product-decisions.md](docs/product-decisions.md)** holds what the app does, and why. Read it before changing how the app behaves.
- **This file** holds instructions to follow while writing code, docs or comments.

If something fits here and in a decisions file, put it in the decisions. Claude Code loads the architectural ones with this line:

@docs/architectural-decisions.md

## GitHub

- Prefix comments with `**Claude:**`, in bold. This covers every comment Claude posts on a pull request or issue, including replies to a review. They are posted from the owner's account, so the prefix shows who wrote them.

## Files

- Give each top-level type its own file, enums included. Kotlin allows several in one file, but we don't do that.
- Types nested in another stay with their parent, such as `AlarmSession.State` or the kinds of a sealed interface. If a second class has one as a property, move it to its own file: `PuzzleOperator` is in both `PuzzleQuestion` and `PuzzleQuestionType`. Do the same if it has rules of its own, as `PuzzleQuestionType` does.
- Names say what a class is about without needing its package, such as `AlarmSession` instead of `Session`.
- Group source files by subject in `:domain`, such as `alarms`, `mathPuzzles` and `clock`, and by the part of Android they deal with in `:app`, such as `ui`, `notifications` and `system`. Plain data types go in the subject's `data` subfolder, unless the subject has nothing else.
- Give every class a short doc comment that says what it is for.
- Values that someone might tune go in the subject's config class, such as `alarms/AlarmConfig.kt`. `DomainConfig` joins those in `:domain`, and `AppConfig` adds those in `:app`.
- Avoid `companion object`. Tunable values go in a config class, other fixed values in a private property, and another way to create an object in a second constructor. The exception is a test's `@MethodSource` lists, which JUnit needs to be static.
- Put a function on the class whose data it uses, not loose in a file, whether it is `internal` or public. The exceptions are Compose screens and the test providers in `_support`.

## Tests

- Source classes and test classes match one to one, by name and folder: `alarms/AlarmRules.kt` has `alarms/AlarmRulesTest.kt`. A test goes with the class whose behaviour it checks.
- A data class's test creates one object by position and one by name, with a different value for each property, and compares them. Without it, reordering two properties of the same type would silently swap their values.
- An enum's test lists its values, using `entries`, so that they cannot change by accident. A sealed interface's test lists its kinds.
- Nested types are tested with their parent.
- A test file holds only its test class. Any other class goes in its own file in `_support`, even if one test uses it.
- Test helpers go in a `_support` subfolder of the tests. Otherwise it is unclear why their names don't end in `Test` and why they match no source file.
- Functions that build test data go in `_support/<What>Provider.kt`, such as `AlarmSetProvider.kt`.
- Put setup that most tests in a class share in properties of that class. JUnit makes a new object for each test, so nothing carries over.
- When tests differ only in their data, write one `@ParameterizedTest` with a `@MethodSource`, and name each case with `argumentSet`. Keep separate tests where the steps differ.
- Never wait out a real time limit. Pass in a config with short times: device tests get theirs from `_support/DeviceTestApplication.kt`. The installed app always uses the real times, so make a check that would need waiting a device test, not one done by hand.
- Add anything the emulator cannot check to [real-phone-tests.md](docs/real-phone-tests.md).
- Unit tests give the same result every time. Random tests go in `_explore`, tagged `explore`, and only run with `task test:explore`. That task is for the owner to run: Claude does not run it unless asked, and neither does CI. Turn anything they find into a unit test.

## Diagrams

- Save draw.io diagrams as `.drawio.svg` and embed them as images.
- If a Mermaid diagram needs its layout fought over, switch to draw.io.
- Always use light versions, not dark.
- Every class in the table of parts in [technical-design.md](docs/technical-design.md#structure) is also in the structure diagram.
- Draw interfaces as UML balls and sockets, not class boxes.
