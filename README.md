# SeriousAndroid

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android)
![Architecture](https://img.shields.io/badge/Target-ARM64-blue)
![Language](https://img.shields.io/badge/Language-C%2B%2B-00599C?logo=cplusplus)
![Language](https://img.shields.io/badge/Language-Java-orange)
![Status](https://img.shields.io/badge/Status-In%20Development-yellow)
![Version](https://img.shields.io/badge/Version-0.5-yellow)

**Classic gameplay. Modern handheld experience.**

[English](README.md) | [Español](README.es.md)

<p align="center"><img src="app/src/main/res/drawable-nodpi/seriousandroid_logo.png" alt="SeriousAndroid" width="128"></p>

## About

SeriousAndroid is an unofficial open-source native Android port of Serious Sam Classic based on Croteam's Serious Engine and previous open-source Android work. It focuses on controller support, handheld usability, performance and maintainability without emulation.

Both encounters run in one APK (`com.seriousandroid`), with independent native runtimes, game data and settings.

## Supported games

- Serious Sam Classic: The First Encounter (TFE)
- Serious Sam Classic: The Second Encounter (TSE)

The HD and XBLA versions are not supported game assets.

## Development goals

- Native ARM64 and ARM32 execution.
- Accessible physical controller mapping, JSON profiles, calibration and reliable navigation.
- Editable touch layouts, skins, individual opacity and automatic visibility.
- Original classic game assets, an integrated importer and archive integrity checks.
- Graphics presets, internal resolution, FPS limits and performance evaluation.
- Consistent English and Spanish interfaces, a handheld-oriented launcher and original cover support.
- Stability, reproducible builds, maintainable source code and future multiplayer compatibility.

## Project status

Version 0.5 is the first public-release candidate. Previous builds were compiled and tested on the Retroid Pocket 6. This revision adds a shared dark theme, categorized mapper, original-cover import, native stability fixes and CI configuration. The latest complete APK and the new changes still require build and physical-device verification before public distribution.

## Target devices

Development initially focuses on Android handhelds, particularly the Retroid Pocket 6. Integrated, USB and Bluetooth controllers are supported by the input system; compatibility varies by device. Android 7.0 (API 24) is the configured minimum. Other devices require testing.

## Installation

SeriousAndroid requires a legitimate copy of the original PC games. Commercial game assets are not included. APKs, when published, are available through [GitHub Releases](https://github.com/mnarvaezl1999/Serious-Android/releases). Install the single APK once, then import each game separately.

### Serious Sam Classic: The First Encounter

1. Obtain a legitimate copy of [TFE](https://store.steampowered.com/app/41050/Serious_Sam_Classic_The_First_Encounter/).
2. Locate the game installation and copy its original `.gro` files and `Levels/` directory, if present, to a folder accessible to Android.
3. Open SeriousAndroid, select **Import game folder** under TFE and grant access to that folder.
4. In **Game data**, verify or repair the installed archives and choose **Play**.

The original main archive can be `1_00_a.gro` or `1_00c.gro`. Do not rename or mix editions. Example layout (other legitimate releases may differ):

```text
SeriousSamTFE/
├── Levels/            (if provided)
├── 1_00_a.gro         (or 1_00c.gro)
├── 1_00_music.gro
├── 1_00_scripts.gro   (name may vary)
├── 1_00_ExtraTools.gro
└── 1_04_patch.gro
```

### Serious Sam Classic: The Second Encounter

1. Obtain a legitimate copy of [TSE](https://store.steampowered.com/app/41060/Serious_Sam_Classic_The_Second_Encounter/).
2. Copy its original `.gro` files to a separate folder accessible to Android.
3. Select **Import game folder** under TSE, grant access, verify the data and choose **Play**.

```text
SeriousSamTSE/
├── SE1_00.gro
├── SE1_00_Extra.gro
├── SE1_00_ExtraTools.gro
├── SE1_00_Levels.gro
├── SE1_00_Logo.gro
├── SE1_00_Music.gro
├── 1_04_patch.gro
└── 1_07_tools.gro
```

File names and optional archives depend on the edition. CRC checks detect damaged installed files but do not guarantee completeness. Never mix TFE and TSE assets. The importer copies files without deleting their source. Install updates with the same signing certificate and back up important data.

### Controls and graphics

- **Port → Physical controller:** assign actions, calibrate, save and export/import shared JSON profiles. One gameplay controller is active at a time. Conflicting assignments can be explicitly accepted.
- **Port → Touch controls:** choose Auto, Always or Never; open the editor in gameplay to move, resize, add or remove controls and set per-control opacity. Select Auto manually if an earlier preference was Always. The three skins and existing JSON layouts are preserved.
- **NETRICSA:** use the D-pad/sticks, L1/R1, L2/R2 and face buttons; B/START closes the interface. The console-inspired navigation does not reproduce the XBLA interface.
- **Port → Graphics:** choose a preset and run the 30-second performance evaluation (30/60 FPS target). Apply any recommendation only after confirmation.
- **Game data → Choose original cover:** select a locally available cover image for each classic game. Covers remain on the device, are optimized to at most 768 px on the longest side, and are not redistributed with the APK.

### Storage layout

| Data | Location |
|---|---|
| Original archives | `Android/obb/com.seriousandroid/{sstfe,sstse}/` |
| Writable data and saves | `Android/data/com.seriousandroid/files/{sstfe,sstse}/` |
| Touch layout | `MobileControls/TouchControls.json` in each writable directory |
| Shared controller profiles | App-private `files/controller-profiles/` |
| Covers | App-private `files/cover-sstfe.png`, `files/cover-sstse.png` |

## Building from source

### Requirements

| Component | Version |
|---|---|
| JDK | 17 |
| Gradle Wrapper | 8.9 |
| Android Gradle Plugin | 8.7.2 |
| Android SDK | compile / target 30, min 24 |
| Android Build Tools | 34.0.0 |
| Android NDK | 27.0.12077973 |
| CMake | 3.22.1 |
| ABI | arm64-v8a, armeabi-v7a |

### Clone the repository

```bash
git clone --recurse-submodules https://github.com/mnarvaezl1999/Serious-Android.git
cd Serious-Android
git submodule update --init --recursive
```

### Using Android Studio

1. Install [Android Studio](https://developer.android.com/studio), open the repository and configure JDK 17.
2. Install the SDK, NDK and CMake packages shown above and let Gradle sync.
3. Connect an Android device with USB debugging enabled. Use the unified `app` module.

### Using the command line

Install the Android SDK Command-line Tools and required packages:

```bash
sdkmanager "platforms;android-30" "build-tools;34.0.0" "ndk;27.0.12077973" "cmake;3.22.1" "platform-tools"
sdkmanager --licenses
```

On Windows (the reference build host):

```powershell
.\gradlew.bat :app:testReleaseUnitTest :app:assembleRelease -PdevSigning --no-configuration-cache --no-parallel --stacktrace
```

Output: `app/build/outputs/apk/release/`. `local.properties` must point to your SDK. Other host platforms need separate verification; the build includes host-specific native code generation tools.

### APK signing

`-PdevSigning` uses the local debug certificate for tests. For public standalone distribution, configure your private release key through `signing.properties.example` (copy it to ignored `signing.properties`) or the supported environment variables. Build with:

```powershell
.\gradlew.bat :app:assembleRelease -PstandaloneRelease --no-configuration-cache --no-parallel --stacktrace
```

Keep all keys and credentials outside version control. Changing the certificate prevents an in-place update. The current target SDK is for sideloading, not a claim of Google Play eligibility.

### GitHub Actions

The [CI workflow](.github/workflows/android-ci.yml) configures Windows builds, unit tests and development-signed test artifacts. CI does not publish public releases automatically. See [Actions](https://github.com/mnarvaezl1999/Serious-Android/actions) for run status and [release validation](docs/RELEASE-QUALITY-0.5.md) for the test checklist.

## Roadmap

- [x] Create the SeriousAndroid project and unify both encounters in a single APK.
- [x] Implement independent project versioning.
- [x] Add physical controller mapping and JSON profiles.
- [x] Add touch layout editing, skins and automatic visibility.
- [x] Add NETRICSA controller navigation and input deduplication.
- [x] Add graphics presets and a gameplay performance evaluator.
- [x] Add a shared UI theme and local cover import.
- [x] Add native stability fixes and a CI workflow configuration.
- [ ] Validate the 0.5 candidate on physical devices and complete CI.
- [ ] Publish the signed first public release.
- [ ] Extend controller compatibility, haptics, combinations and response curves.
- [ ] Measure and improve performance, frame pacing, memory and input latency.
- [ ] Evaluate modern SDK and rendering technologies.
- [ ] Validate LAN and direct-IP multiplayer; evaluate self-hosted dedicated servers and Android/PC crossplay.

## Contributing

Contributions, bug reports and pull requests are welcome. Include the device model, Android version, encounter, app version, controller, reproduction steps and relevant logs. Never attach commercial assets or credentials.

[Report an issue](https://github.com/mnarvaezl1999/Serious-Android/issues)

## Credits

- [Croteam](https://github.com/Croteam-official/Serious-Engine) — original Serious Engine.
- [Mauricio Narváez](https://github.com/mnarvaezl1999) — SeriousAndroid maintainer.
- [Contributors](CONTRIBUTORS.txt) — historical Android port authors and other contributors.

## License

SeriousAndroid preserves original licenses and third-party attributions. Serious Engine is licensed under the [GNU General Public License version 2](Serious-Engine/LICENSE). Original commercial game assets and cover art are not distributed with this project. Serious Sam and associated trademarks belong to their respective owners. This is an unofficial community project and is not affiliated with or endorsed by Croteam.

---

**SeriousAndroid — Classic gameplay. Modern handheld experience.**
