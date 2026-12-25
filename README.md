# WORDcraft

A client-side Fabric mod for practising category B driving theory and the written ELE.10 renewable energy exam in Polish while playing Minecraft.

This branch (`mc-1.21.1`) contains the **Minecraft 1.21.1 / Java 21** port of WORDcraft 1.7.0. The Minecraft 26.2 edition remains on `main`.

Author: **Miaek** · Version: **1.7.0** · Mod code: **MIT**

The project builds on the recovered sources of WORDcraft 1.6.0. It combines code recovered from that release with preserved sources of its fixes. The original development project and some comments and local variable names were unavailable. See [RECOVERY.md](RECOVERY.md).

## Features

- Import the official category B question catalogue, with automatic downloads of required images and videos.
- Practice sessions, timed exams, answer reviews and locally saved progress.
- Select and submit video answers before playback finishes.
- Automatically try another question when a media download fails.
- Experimental download of all learning media in the background, with a disk-space warning, pause/resume and folder shortcuts.
- In-game download progress, file counts, transfer speed and ETA; displays refresh once per second.
- Linux, Windows and macOS media playback, without bundled FFmpeg/FFprobe command-line programs.

The official driving question bank and its media are imported or downloaded separately. The MIT license covers WORDcraft code and the original ELE.10 exercises. Official driving materials and third-party libraries retain their own terms.

## ELE.10 written practice

Press **K** and choose **ELE.10 · OZE**. The first launch defaults to category B for compatibility. The mod remembers the selected subject and practice topic. ELE.10 needs no network connection. The project includes 160 original Polish questions and explanations written with AI assistance. They are training material for the renewable energy systems qualification, independent of official CKE exam papers.

- **Wybierz dział** limits manual questions (**J**) and automatic practice to a chosen unit. The number beside each unit counts distinct questions attempted. The exam always samples all seven units.
- **Próbny egzamin ELE.10** starts a 40-task mock test after the instructions. Choose one answer with a click, **A–D** or **1–4**. Use **←** and **→** to navigate. **Lista** opens the question grid. **Oznacz** flags a task to revisit. **Oddaj test** asks for confirmation before grading.
- The timer runs for 60 minutes, including time on the question list and confirmation screens. Each correct answer earns one point. Wrong or missing answers earn zero. The written pass mark is 20/40. A cancelled attempt is marked as interrupted and only entered answers affect practice statistics.
- **Statystyki i powtórki** shows the active subject's history. Review a task and select **Wyjaśnienie** for its reasoning.

The [CKE exam format](https://cke.gov.pl/egzamin-zawodowy/egzamin-zawodowy-formula-2019/o-egzaminie/) defines the time, number of questions and written pass mark. The [CKE guide for occupation 311930](https://bip.cke.gov.pl/attachments/download/8620) describes the seven ELE.10 units. WORDcraft chooses the topic distribution for practice. The mod covers the written component only.

### Exercise data

The UTF-8 [question file](src/main/resources/assets/wordcraft/ele10/pl_pl.tsv) has one tab-separated row per task. The columns are a stable ID, prompt, options A through D, key letter and explanation. Keep IDs and answer order stable so older reviews retain their meaning. Assign a new ID when changing the answer key.

The original driving history remains in `config/wordcraft/progress.json`. ELE.10 uses `config/wordcraft/progress-ele10.json` with its own backup. Shared preferences are stored in `config/wordcraft/config.json`.

## Requirements

- Minecraft **1.21.1**
- Fabric Loader **0.19.5 or later**
- Fabric API **0.116.18+1.21.1**
- **JDK 21** to build; Java 21 or later to run

Supported native bundles: Linux x86-64, Windows x86-64, macOS x86-64 and macOS ARM64.

## Build

Install a full JDK 21 and point `JAVA_HOME` to it. A Java runtime without the compiler is insufficient. Gradle is downloaded by the wrapper; no separate Gradle installation is required.

```sh
./gradlew build
```

On Windows, use `gradlew.bat build`. The first build needs an internet connection for Minecraft, Fabric, test dependencies and the media libraries. It does not require an old WORDcraft JAR, decompiler, Python or a local Minecraft installation.

Outputs:

- `build/libs/wordcraft-1.7.0-mc1.21.1.jar` — installable, remapped mod, including the supported native media libraries.
- `build/libs/wordcraft-1.7.0-mc1.21.1-sources.jar` — mod Java sources and resources.

Install only the `-mc1.21.1.jar` in a Fabric 1.21.1 profile. Files marked `dev` are development outputs.

The build filters unused command-line programs from the nested media bundles and compresses the archives. The JNI libraries and third-party notices are retained.

## Test and develop

```sh
./gradlew test
./gradlew verifyDistribution
./gradlew runClient
```

Tests cover the offline ELE.10 question bank, scoring thresholds, navigation, timeout, topic sampling, four-option layout and separate progress files. Driving tests use synthetic local fixtures and a local HTTP server. They cover early video answers, replacement questions, HTTP range downloads, bulk progress, pause/resume, UI method linkage, XLSX import, saved progress recovery and scheduling. UI linkage checks run without opening a game window; they do not replace a visual in-game test.

The default keys are **K** for settings and **J** for a question. They can be changed in Minecraft controls. Preferences and learning progress are stored under the game's `config/wordcraft` directory.

## Source layout

- `src/main/java/pl/wordcraft/client` — Minecraft screens, controls and download overlay.
- `src/main/java/pl/wordcraft/core` — sessions, progress, scheduling and background downloads.
- `src/main/java/pl/wordcraft/data` — question models and XLSX import.
- `src/main/java/pl/wordcraft/download` — HTTPS, remote ZIP access and the official repository.
- `src/main/java/pl/wordcraft/media` — image and video playback.
- `src/main/resources` — metadata, translations, icon, explanations and library notices.

## Licenses

WORDcraft code is provided under [MIT](LICENSE). JavaCV, JavaCPP and FFmpeg have separate licenses; the full notices and corresponding source links are included under [`src/main/resources/META-INF`](src/main/resources/META-INF). See [THIRD_PARTY.md](src/main/resources/META-INF/THIRD_PARTY.md).

Release notes are in [CHANGELOG.md](CHANGELOG.md).

## Download troubleshooting

On Windows, WORDcraft combines the trusted CA certificates from Java and the current-user and local-machine Windows root stores. An empty or inaccessible Windows store does not replace Java's trusted roots. The downloader also includes the public Certum Trusted Root CA certificate currently used by gov.pl for compatibility with older stores. Its SHA-256 fingerprint, validity, CA constraints and self-signature are checked before use. Source and fingerprint information are in `META-INF/wordcraft-certificates/README.txt`. Explicit JVM trust-store settings retain priority; HTTPS verification remains enabled.

If automatic preparation fails, open **Ustawienia nauki → Raport bazy** in WORDcraft. The report includes the failed operation, Java/runtime version, active trust-store configuration and underlying exceptions, distinguishing HTTPS validation, DNS, timeouts and file-access failures. Custom trust-store passwords and paths are not displayed. Minecraft's `logs/latest.log` also contains the complete exception under `Automatic preparation failed`.
