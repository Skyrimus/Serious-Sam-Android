# SeriousAndroid 0.5 — personal release candidate

This update assumes the unified APK and patches 02, 03-logo02 and 04 are present.

## Changes
- TFE main archive check accepts `1_00_a.gro` or `1_00c.gro` (case insensitive); TSE still requires `SE1_00.gro`. Import and audit use the same predicate, preserve the original archive edition name, and do not rename an A archive into C. All archives retain CRC validation and atomic replacement. The native stream code scans `.gro` files by extension rather than a hardcoded principal name. The audit warns if two main variants are installed; use one coherent edition, not a mixture.
- APK version name 0.5, version code 1055 (previously 1053/1054). Native menu displays the port version instead of allowing the PC `Sam_Version.var` to overwrite it. Existing signature, package and logo are untouched. The APK and both runtimes now read the same `version.properties`; external `SSA_VERSION` overrides are no longer used by Gradle.
- Launcher: per-game Play, data submenu (import, verify, repair, replace main archive), Port; shared controller tools; About/project link. Native Options entry is `Port`; the settings activity retains its localized full title. Original engine Audio/Rendering/Player/Network/Advanced/Add-on menus remain available.
- Port: independent preference screens for physical controller, touch, graphics, screen/HUD, aim assist, gyro/shortcuts, diagnostics, About. Existing preference keys and graphic presets retained. JSON profile editor groups actions, displays readable button/axis names, allows clearing/inversion and uses calibration sliders with inheritance switches. Existing JSON v1 remains compatible.
- NETRICSA: keyboard/controller events are routed to the native computer handler. D-pad/left stick horizontal selects messages, vertical scrolls text; L1/R1 cycles categories; triggers/right stick page scroll; A marks read/advances, X next unread, Y statistics, B/START/assigned NETRICSA key exits. Stick/hat navigation uses directional edges; this is a console-inspired mapping, not a reconstruction of the XBLA UI.
- Touch: Classic, Serious yellow, Minimal skins; editor from Port > Touch controls > Edit touch layout (resume gameplay), or long press gear during gameplay. Drag/select control, adjust individual size, save; Edit tools adds/removes supported buttons (including NETRICSA and reload) or discards unsaved edits. Joystick cannot be deleted. Existing per-game `MobileControls/TouchControls.json` is read, validated and saved atomically; old joystick sizes of zero retain defaults. It is a landscape layout in screen pixels, not yet a portable cross-device editor. Native game continues running in the background during editing; choose a safe area.

## Local validation
- Java syntax parsed with Java 17; Android resource XML parsed and string/array references checked against active resource sets.
- JVM harness with minimal Android context stubs: TFE alternate filename, case insensitivity, canonical filename, TFE/TSE path separation, GRO ZIP integrity, corrupt GRO rejection, SHA-256 audit and missing/invalid state.
- Git patch apply checks. No Android SDK/NDK build or physical device available in this environment. No copy of the user's real GRO provided; game startup and compatibility are unverified. Test on device before tagging release.

## Device acceptance
1. Build `:app:assembleRelease -PdevSigning` with previous lint correction. Install as update; do not clear app data.
2. On TFE select Data > Import game folder containing `1_00_a.gro` plus other original archives. Verify report, start TFE and load first level. Verify TSE and start its first level too.
3. Confirm version 0.5, logo, GitHub link and Port settings categories.
4. Open NETRICSA via assigned key, verify D-pad (including analog hat), L1/R1, A/X/Y, B and triggers. Make sure normal gameplay input returns correctly.
5. Change and save a controller profile; reopen both games and confirm it persists. Verify graphics presets and test.
6. Force touch controls visible, choose skin, edit in a safe location, move and resize stick/button, add reload and NETRICSA, save. Restart and verify layout. Reopen editor, modify and discard; verify prior layout. Check automatic hiding with physical controller.
