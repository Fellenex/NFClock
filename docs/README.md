# NFClock documentation

Requirements for rebuilding NFClock in Kotlin, based on the 2015 [project poster](../Poster325.pdf).

| Document | Contents |
|---|---|
| [requirements.md](requirements.md) | What the app must do, with a source for each requirement, plus Android constraints and risks |
| [domain-model.md](domain-model.md) | The concepts, scheduling rules and ringing states, with worked examples |
| [product-decisions.md](product-decisions.md) | How the poster's ambiguities were settled |
| [technical-design.md](technical-design.md) | How the app will be built: structure, scheduling, ringing, NFC, testing and build order |
| [architectural-decisions.md](architectural-decisions.md) | The main choices about how the app is built, and why |
| [legacy-app.md](legacy-app.md) | What the 2015 Java code does and does not do |

When the sources disagree, [product-decisions.md](product-decisions.md) wins, then later poster phases over earlier ones. The Java code is never the deciding source.

## Building

The Android tools run in Docker, so the computer only needs Docker Desktop and [Task](https://taskfile.dev). Run `task` to list the commands. To see the app without a phone, run `task emulator` and then `task install`, and open [the emulator's screen](http://localhost:6080/vnc.html?autoconnect=true&resize=scale) in a browser. Only this computer can reach it. The emulator has no sound and cannot read NFC tags, and `task down` resets it. The first run downloads the Android SDK and accepts [its licence](https://developer.android.com/studio/terms).

**Status:** requirements settled 2026-12-24. Technical design merged 2026-12-25. Building has started, following the [build order](technical-design.md#build-order).
