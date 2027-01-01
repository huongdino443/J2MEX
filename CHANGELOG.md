# J2MEX Changelog

## J2MEX 0.2.1

#### Interface

- Refine Frosted Glass surfaces and popup layouts.
- Improve collection cards, task overview, and long-title display.
- Match the game-data sync picker’s portrait spacing to the Auto Click popup.
- Center the About popup within the visible area between the Android system bars.
- Match the game-data sync search field’s corners to the app’s 8dp input style.
- Recenter the sync confirmation after the search keyboard closes.
- Shorten the game-data replacement warning.

#### Fixes

- Fix Android 10 crashes when scrolling an open collection in landscape.
- Keep the Android status and navigation bars visible throughout LCDUI, including text input.
- Keep the wallpaper and Frosted Glass backdrop behind Android system bars during Android 10 text input.
- Show input validation errors immediately in a field-width bubble, wrapping long messages without changing popup dimensions.

**Install this update over 0.2.0 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.2.0

#### Game settings and controls

- Save, edit, and reuse per-game settings profiles, and choose a default profile for newly added games.
- Configure SOCKS5 or HTTP proxy profiles for supported game network connections.
- Improve gamepad templates, physical-key mapping, and controller input mapping, including analog sticks and triggers.
- Add Auto Click for timed virtual-key presses and touch points, with settings saved per game.
- Add a full-screen gameplay option that hides the status and navigation bars.

#### Game library and sessions

- Set a custom display name for each game and restore its original title at any time.
- Cache game details and icons to make the library faster to reopen.
- Transfer save data from another game installation, replacing destination data after confirmation while leaving the source untouched.
- Improve game import and running-game session handling.

#### MIDP compatibility and media

- Add direct video playback support for MIDlets that use MMAPI VideoControl.
- Improve MMAPI audio playback, player state handling, and media-file discovery.
- Improve loading of older MIDlets with incomplete or malformed class-file metadata, and prevent early Canvas painting from blocking startup.
- Fix delayed Canvas startup in MIDlets that run a newly created setup thread synchronously from startApp.
- Close active network connections when memory editing begins, keeping memory editing isolated from online activity.

#### Graphics and display

- Fix the game canvas disappearing on some Android versions when its outline is disabled.
- Fix black letterbox areas when the CRT Grid or LCD filter is enabled.

#### Interface

- Standardize popup sizing, spacing, scrolling, and footer placement across game settings, the launcher, collections, EdgeSwipe, the memory editor, and update prompts.
- Improve popup and keyboard behavior across portrait, landscape, and full-screen layouts.
- Add raised and inset neumorphic surfaces to non-glass settings and collection cards, gamepad and key-mapping controls, memory-editor selections, and Auto Click controls; preserve the Frosted Glass appearance.
- Replace hard outlines with soft diffuse shadows on app-owned popups and selected non-glass action buttons.
- Refine the gamepad editor, task overview, native game menus, and text-entry controls.

**Install this update over 0.1.10 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.1.10

#### Game settings and controls

- Add reusable per-game settings profiles.
- Improve virtual gamepad editing, diagonal input, and key-mapping layouts.
- Let full-screen Canvas extend into camera-cutout and navigation-bar areas while honoring the status-bar setting.

#### Interface

- Refine canvas-scale interaction and popup layouts.
- Improve functionality and visual experience in selected frosted-glass interface components.
- Improve update prompts and scrolling content; group open-source components by license.

#### Compatibility

- Fix text-entry layout and canvas visibility when the canvas outline is disabled on older Android versions.
- Respect camera scope masks when rendering M3G scenes.

**Install this update over 0.1.9 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.1.9

#### Audio and MIDI

- Replace the hand-wired MIDI playback path with native Sonivox synthesis.
- Add shared sound-bank selection and improve audio file discovery and player handling.
- Preserve seek positions when asynchronous audio-start acknowledgements arrive late.

#### Graphics and display

- Add pixel-art upscaling options and improve canvas scaling controls.
- Improve Vietnamese bitmap font rendering and M3G/Micro3D compatibility.

#### Interface

- Improve game settings, file management, and library interactions.
- Show background-running games with a centered play-circle indicator.

**Install this update over 0.1.8 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.1.8

#### Rendering

- Add per-game enhanced resolution options and the LCD filter.
- Improve high-resolution frame presentation and bitmap font rendering.

#### Fixes

- Fix M3G transparency, texture updates, lighting, and other rendering edge cases.
- Improve Micro3D compatibility and per-game display controls.

**Install this update over 0.1.7 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.1.7

#### Game data and library

- Add a data-sync option to copy saves from an existing compatible game into a new installation without changing the source game.
- Add a list view for games and improve game-library responsiveness after launch and rotation.
- Keep data sync unavailable after the new game has created real save data, and make it available immediately after resetting game data.

#### Game sessions and compatibility

- Fix returning to a running game from its foreground notification on Android 10 after returning to the J2MEX launcher.
- Fix launcher rotation crashes on Android 10.
- Add compatibility for the Vodafone V10 3D graphics API and improve selected-game feedback in Micro3D titles.

#### Interface

- Size supported popups and native LCDUI dropdowns using the shortest screen edge.
- Add the frosted-glass interface and customizable wallpapers.
- Improve dialog layouts, including keyboard and landscape behavior.
- Improve memory editing and emulation-speed controls, including immediate keyboard access for batch edits.

**Install this update over 0.1.6 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.1.6

#### Multiple game sessions

- Improve isolation and lifecycle handling for up to five active game sessions.
- Improve foreground notification startup and cleanup for background games.

#### Game library and controls

- Show game display name, vendor, version, description, and other JAR metadata.
- Improve collection icons, gamepad editing, and per-game physical key mappings.
- Enable game-requested vibration by default, with a setting to turn it off.

#### MIDP compatibility

- Open MIDlet web links in the Android browser and improve first-launch behavior for cloned MIDlets.
- Improve shared-storage file access, Bluetooth, and local network connections.

#### Memory editor

- Improve search history, batch editing, and safeguards for memory editing.

#### Interface

- Standardize popup sizing and text-field styling across the app.
- Improve update, collection, and game-information dialogs.

**Install this update over 0.1.5 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.1.5

#### Background performance

- Fix offline games failing to continue gameplay updates while running in the background. They now keep progressing without rendering frames, reducing CPU usage.
- Online game behavior remains unchanged.

#### Audio

- Background game audio continues to progress silently in Tasks; audio for the currently displayed game remains unchanged.

**Install this update over 0.1.4 without uninstalling; existing app and game data will be retained.**

## J2MEX 0.1.4

#### Game sessions

- Add the Tasks screen for up to five active games, with swipeable previews that preserve each game's orientation and session order.
- Show the selected game's live Java heap usage and indicate active games in the launcher.
- Keep game audio playing while viewing Tasks or returning to the launcher, and pause canvas drawing whenever a game is not visible.
- Open a running game from its launcher icon, stop it from the launcher, and return to the correct screen from Android notifications.
- Show separate ongoing notifications for background games only while background activity is enabled.

#### Controls and interface

- Redesign the edge-swipe menu as two swipeable pages, with log export on the second page and an updated Tasks label.
- Use J2MEX-styled dialogs and place primary actions on the right.
- Keep the command bar visible when the Android keyboard opens from a text field, including on Android 10.

#### Settings and compatibility

- Default the status bar setting to off and background activity to on.
- Improve session preview orientation, cutout handling, and lifecycle behavior when returning to J2MEX.

**Install this update over 0.1.3 without uninstalling; existing app and game data will be retained.**

## 0.1.3

#### Display and controls

- Add a per-game orientation choice for system, portrait, or landscape and apply it before the game starts.
- Respect display cutout safe areas across the launcher, settings, file manager, gamepad, and in-game overlays.
- Improve virtual gamepad layout positioning and landscape LCDUI form behavior while the Android keyboard is open.
- Keep launcher search navigation and file-manager actions visible above the Android keyboard.

#### Runtime and graphics

- Improve returning to an active game from its foreground notification or the Android launcher.
- Improve runtime logging and session lifecycle handling.
- Add conservative M3G frustum culling and an optional GLES2 rendering path with the Java renderer as fallback.
- Improve M3G rendering compatibility while retaining the validated Java rendering path.

#### Updates

- Check for new releases automatically when the app opens online, while retaining manual checks.
- Style update prompts and progress screens to match J2MEX, with scrollable release notes and a two-hour automatic-check interval.
- Keep “Remind me later” available; a postponed update is shown again after 12 hours when the app is opened.

**Install this update over 0.1.2 without uninstalling; existing app and game data will be retained.**

## 0.1.2

Changes since 0.1.1:

### Runtime and compatibility

- Improve high-speed emulation performance while preserving rendered output and the established speed presets.
- Add a MIDlet picker for game archives that contain multiple MIDlets.
- Improve compatibility with cloned MIDlets and older Java ME class/return behavior.
- Reduce repetitive diagnostic output, including temporary performance-profiling messages.

### Memory editor

- Search Int8, Int16, UInt16, Int32, Int64, Float32, and Float64 values in game memory.
- Add type filtering, paged results, multi-selection, and bulk editing with layouts adapted to portrait and landscape.
- Restrict memory editing to offline sessions; after editing starts, keep network access blocked for the rest of that session, including remote M3G resource downloads.

### Background activity

- Add an optional, default-off background activity setting in both the app settings and edge-swipe settings.
- Show an ongoing notification while a game runs in the background, and improve foreground-service handling when switching away from and back to a game.

These compatibility fixes affect games such as Avatar NST, Ngọc Rồng, and Ma thú viễn chinh.

**Install this update over 0.1.1 without uninstalling; existing app and game data will be retained.**
