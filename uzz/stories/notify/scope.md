# Project Name: WakeMeUp — Notification
**Version:** 0.2.0

## Overall Description
Everything the user sees, hears and does when a meeting is about to start. A full-screen,
always-on-top overlay on every screen shows the meeting, a live countdown with a progress bar,
and the actions: join, snooze, dismiss. A sound accompanies it. The overlay never closes by
itself: it goes away only when the user acts on it (or presses Esc / clicks the background).
Calendar polling and scheduling are in `calendar/scope.md` and the main scope; the settings of
sound and test notification are in `settings/scope.md`.

Decisions:
* **Overlay**: undecorated, covers all screens, fade-in 300 ms, does not steal keyboard focus. No auto-close and no clock: the countdown replaces both.
* **Countdown**: "Meeting starting in HH:MM:SS" in the status pill, coloured by urgency (green, yellow, red, red/white flashing after the start); the pill has a fixed width. The progress bar sits on top of the text in the same box and colour, full when the overlay is shown and empty at the start time. After a snooze the countdown still runs to the real start.
* **Join**: opens the http/https/msteams link; if the browser cannot be opened, the link is copied to the clipboard and the overlay stays open.
* **Sound**: bundled sounds (chime default) or a custom file, one play per notification, system beep as fallback.
* **Snooze**: 1, 5, 10 minutes or until the meeting starts (1 minute before), at most 3 per meeting, shown as "Snoozed n/3".
* **Join when it starts** (new): a Snooze menu item, below "Until meeting starts" after a separator, shown only for meetings with a joinable link. It closes the overlay and, at the real start time, joins silently (link opened as *Join* does, no overlay, no sound). It is not a snooze: it is not counted, it is offered also when the maximum of snoozes is reached, and it shows no "Snoozed n/3". If the start has already passed it joins immediately. It is kept in memory only and is cancelled by dismissal, calendar cancellation or move, or quitting the app; a later snooze or join for the same meeting replaces it.
* **Dismiss**: closes for good this occurrence of the meeting, cancels pending snoozes and joins, with a 5-second undo; persisted in `dismissed.json`.
* **Command line**: `--now` and a scheduled single notification trigger the overlay; invalid arguments print the full help.

## In-Scope Capabilities
* **Overlay**:
  - [x] Full-screen, always-on-top overlay on all screens, closable with Esc or a click on the background (notify/US-000005)
  - [x] Live countdown with colour states and a progress bar in the same box, no auto-close, no clock (notify/US-000006)
* **Actions**:
  - [x] One-click Join with clipboard fallback (notify/US-000007)
  - [x] Snooze options with limit and status (notify/US-000009)
  - [ ] "Join when it starts" item in the Snooze menu, for meetings with a joinable link, with the rules above (to be written)
  - [ ] The pending join is scheduled through the snooze scheduler for the real start time and logged at INFO when chosen and when joined
  - [ ] The pending join is cancelled by dismissal, calendar cancellation or move, and replaced by a later choice for the same meeting
  - [x] Dismiss with undo and persistence (notify/US-000010)
* **Sound**:
  - [x] Configurable sound with volume and fallback (notify/US-000008)
* **Command line**:
  - [x] Trigger a notification from the command line (notify/US-000022)
  - [x] Full help on invalid arguments (notify/US-000033)

## Out-of-Scope / Future Enhancements
* Joining some minutes before the start, or a configurable offset
* Persisting a pending join across a restart
* A visible sign of a pending join (tray entry, countdown, "Cancel auto-join"); until then it can only be cancelled by dismissing the meeting
* Notice, sound or confirmation at the moment of the auto-join
* Auto-joining every meeting by a setting or a calendar rule
* Auto-join for meetings without an online link
* Snoozing or joining from the tray / menu bar (scheduler/US-000012)
* Native system banners, sound or alert at colour thresholds, MP3 sounds

## Technical Context & Infrastructure
* **Development Toolchain**: Maven + JavaFX 25 + Java 25
* **Target Systems/Platforms**: macOS (primary), Windows/Linux (future)
* **Related**: `JoinMeeting`, `OverlayController`, `OverlayManager`, `NotificationScheduler` (scheduler/US-000011)
* **Project Reference Docs**:
  - Coding Standard: `../../project/coding_standard.md`
  - Development Framework: `../../project/development_framework.md`

### Keywords
* overlay
* countdown
* join
* auto-join
* snooze
* dismiss
* sound
