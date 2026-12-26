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

- Prefix comments with `Claude:`. This covers every comment Claude posts on a pull request or issue, including replies to a review. They are posted from the owner's account, so the prefix shows who wrote them.

## Files

- Give each top-level type its own file, enums included. Kotlin allows several in one file, but we don't do that.
- Types nested in another stay with their parent, such as `AlarmSession.State` or the kinds of a sealed interface.
- Names say what a class is about without needing its package, such as `AlarmSession` instead of `Session`.
- Plain data types go in a `data` subpackage.
- Give every class a short doc comment that says what it is for.
- Values that someone might tune go in `DomainConfig`, not in a `companion object`.

## Tests

- Test helpers go in a `_support` subfolder of the tests. Otherwise it is unclear why their names don't end in `Test` and why they match no source file.
- Functions that build test data go in `_support/<What>Provider.kt`, such as `AlarmSetProvider.kt`.
- Put setup that most tests in a class share in properties of that class. JUnit makes a new object for each test, so nothing carries over.
- When tests differ only in their data, write one `@ParameterizedTest` with a `@MethodSource`, and name each case with `argumentSet`. Keep separate tests where the steps differ.
- Unit tests give the same result every time. Random tests go in `_explore`, tagged `explore`, and only run with `task test:explore`. Turn anything they find into a unit test.

## Diagrams

- Save draw.io diagrams as `.drawio.svg` and embed them as images.
- If a Mermaid diagram needs its layout fought over, switch to draw.io.
- Always use light versions, not dark.
- Draw interfaces as UML balls and sockets, not class boxes.
