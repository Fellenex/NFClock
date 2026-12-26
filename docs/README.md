# NFClock documentation

Requirements for rebuilding NFClock in Kotlin, based on the 2015 [project poster](https://github.com/Fellenex/NFClock/blob/6e52bf142edcc08bb4bb26f9e734225a1a597bd9/Poster325.pdf), which is kept in the git history.

| Document | Contents |
|---|---|
| [requirements.md](requirements.md) | What the app must do, with a source for each requirement, plus Android constraints and risks |
| [domain-model.md](domain-model.md) | The concepts, scheduling rules and ringing states, with worked examples |
| [product-decisions.md](product-decisions.md) | How the poster's ambiguities were settled |
| [technical-design.md](technical-design.md) | How the app will be built: structure, scheduling, ringing, NFC, testing and build order |
| [architectural-decisions.md](architectural-decisions.md) | The main choices about how the app is built, and why |
| [legacy-app.md](legacy-app.md) | What the 2015 Java code does and does not do |

When the sources disagree, [product-decisions.md](product-decisions.md) wins, then later poster phases over earlier ones. The Java code is never the deciding source.

To run the app or see what is planned, start with the [main README](../README.md).
