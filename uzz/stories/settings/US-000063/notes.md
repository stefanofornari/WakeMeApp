# Notes — settings/US-000063

- **Look-ahead**: the poller's window (15 min by default) is too short to show a useful next meeting, so after each successful poll `CalendarPoller` makes a second query for the next 24 hours (or the window if longer). It is made only when `onNextMeeting` is registered, so scheduling and the existing poller tests are unaffected. Decided with the user. Cost: one more calendar request per poll (a second download for an ICS feed).
- **A failed look-ahead** is logged at FINE and keeps what the tray shows; only the main query decides whether a poll succeeded.
- **No poll needed to refresh**: the poller keeps the eligible meetings of the last look-ahead, recomputes the next one on dismiss/undo, and schedules a one-shot on its own executor at the start of the shown meeting.
- **Tooltip**: when a calendar is configured it is the next-meeting text (never plain "WakeMeApp"); without a calendar it stays "WakeMeApp - no calendar configured". `Tray.TOOLTIP` was removed.
- **Calendar changed**: `CLILauncher.calendarChanged` resets the tray to "—" together with the last update.
- **Title cut**: first 25 characters plus "…" (a title of exactly 25 is not cut).
- **Not verified**: the hover tooltip on a real macOS menu bar (dorkbox `setTooltip`); the unit tests use a fake view.
