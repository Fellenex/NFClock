# Conventions

How to work in this repo.

## Where to write things down

Each rule has one home, and none goes in local memory:

- **[architectural-decisions.md](docs/architectural-decisions.md)** holds what was chosen for NFClock, and why. Use it if someone might ask "why is it like this?" or want to reopen the choice. It includes the rules for naming classes and choosing a diagram tool.
- **This file** holds instructions to follow while writing code, docs or comments.

If something fits both, put it in the decisions. Claude Code loads them with this line:

@docs/architectural-decisions.md

## GitHub

- Prefix comments with `Claude:`. This covers every comment Claude posts on a pull request or issue, including replies to a review. They are posted from the owner's account, so the prefix shows who wrote them.

## Files

- Give each top-level type its own file, enums included. Kotlin allows several in one file, but we don't do that.
- Types nested in another stay with their parent, such as `Session.State` or the kinds of a sealed interface.
- Plain data types go in a `data` subpackage, such as `domain/data/`.
- Test helpers go in a `_support` subfolder of the tests. Otherwise it is unclear why their names don't end in `Test` and why they match no source file.

## Diagrams

- Save draw.io diagrams as `.drawio.svg` and embed them as images.
- If a Mermaid diagram needs its layout fought over, switch to draw.io.
- Always use light versions, not dark.
- Draw interfaces as UML balls and sockets, not class boxes.
