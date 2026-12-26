# NFClock

An Android alarm clock for people who sleep through alarms. To turn an alarm off, you tap your phone on an NFC tag, which you put somewhere that gets you out of bed.

There are two kinds of alarm:

- **Classic** rings at one time, and can be snoozed.
- **Marathon** rings again and again between two times, such as every 15 minutes from 08:00 to 09:00. It cannot be snoozed.

If you do not need a tag, either kind can use a math puzzle or a tap on the screen instead.

**NFClock is still being built.** It started as a student project in 2015 and is now being rewritten in Kotlin. For now the app opens to an empty home screen. See the [roadmap](#roadmap) for what comes next.

## Run it on your computer

You need [Docker Desktop](https://www.docker.com/products/docker-desktop/) and [Task](https://taskfile.dev/docs/installation). Everything else, including the Android tools, runs inside Docker.

### On an emulator

1. Start the emulator. The first time takes a while, and the emulator uses about 10 GB of disk space.

   ```
   task emulator
   ```

2. Build the app and install it.

   ```
   task install
   ```

3. Open [the emulator's screen](http://localhost:6080/vnc.html?autoconnect=true&resize=scale) in your browser, and start NFClock from its list of apps.

4. When you have finished, stop everything. This also resets the emulator.

   ```
   task down
   ```

The emulator has no sound and cannot read NFC tags. It needs KVM, so it runs on Linux, or on Windows with WSL 2, but not on a Mac.

### On your own phone

You need Android 11 or later to connect this way, and the phone and computer must be on the same Wi-Fi network.

1. On the phone, turn on [developer options](https://developer.android.com/studio/debug/dev-options), then **Wireless debugging**.
2. Choose **Pair device with pairing code**, and use the address and code it shows. You only do this once per phone.

   ```
   task pair ADDR=192.168.1.20:37123 CODE=123456
   ```

3. Go back to the main **Wireless debugging** screen and use the address there. Its last part is different from the one for pairing.

   ```
   task connect ADDR=192.168.1.20:41555
   ```

4. Build the app and install it.

   ```
   task install
   ```

### Other commands

| Command | What it does |
|---|---|
| `task` | Lists every command |
| `task test` | Runs the unit tests |
| `task test:explore` | Runs random timelines, to look for problems the unit tests miss |
| `task test:device` | Runs the device tests on every connected phone and emulator |
| `task lint` | Checks for common Android problems |
| `task build` | Builds the app without installing it |
| `task shell` | Opens a shell with the Android tools |

Building the Docker image accepts the [Android SDK licence](https://developer.android.com/studio/terms) for you.

## Roadmap

Each step is one pull request that leaves the app working.

| Step | What it adds | Status |
|---|---|---|
| 1. Project | A Kotlin app that builds, installs and runs its tests | Done |
| 2. Rules | The logic for when alarms ring, with nothing to see yet | In review |
| 3. A basic alarm clock | Set a Classic alarm, have it ring over the lock screen, and tap to stop it | Next |
| 4. Marathon, snooze and sounds | Repeating alarms, snoozing and your own sounds | |
| 5. NFC | Register tags and use them to silence alarms | |
| 6. Remaining features | Math puzzles, skipping an alarm early, and settings | |
| 7. Release | Google Play, after checks on real phones | |

NFClock becomes usable as an ordinary alarm clock after step 3, and does what it is meant for after step 5. The [build order](docs/technical-design.md#build-order) has the details.

## Documentation

| To find out | Read |
|---|---|
| What the app must do | [Requirements](docs/requirements.md) |
| How alarms behave, with examples | [Domain model](docs/domain-model.md) |
| How it is built | [Technical design](docs/technical-design.md) |
| Why it works the way it does | [Product decisions](docs/product-decisions.md) and [architectural decisions](docs/architectural-decisions.md) |
