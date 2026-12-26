# Conventions

How to work in this repo. Add new conventions here, not to local memory. Design decisions belong in [architectural-decisions.md](docs/architectural-decisions.md).

## GitHub

- Prefix comments with `Claude:`. This covers every comment Claude posts on a pull request or issue, including replies to a review. They are posted from the owner's account, so the prefix shows who wrote them.

## Files

- Give each top-level type its own file, enums included. Kotlin allows several in one file, but we don't do that.
- Types nested in another stay with their parent, such as `Session.State` or the kinds of a sealed interface.
- Plain data types go in a `data` subpackage, such as `domain/data/`.
- Test helpers go in a `_support` subfolder of the tests. Otherwise it is unclear why their names don't end in `Test` and why they match no source file.

## Names

- An interface gets the plain name, and its only implementation ends in `Impl`: `AlarmRepository` and `AlarmRepositoryImpl`. Don't use a `Default` prefix.
- Name repositories after their data, not their database: not `RoomAlarmRepository`.
- Classes that wrap an Android service keep names such as `SystemAlarmScheduler`.

## Diagrams

- Use draw.io (`.drawio.svg`, embedded as an image) where layout matters, and Mermaid for simple diagrams. If a Mermaid diagram needs its layout fought over, switch to draw.io.
- Always use light versions, not dark.
- Draw interfaces as UML balls and sockets, not class boxes.
