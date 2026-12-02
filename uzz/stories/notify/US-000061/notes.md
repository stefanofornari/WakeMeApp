# Notes for notify/US-000061 — Join When the Meeting Starts

## Decisions
* The join is a task of the snooze scheduler with its own action: `NotificationScheduler.scheduleJoin(notification, action)`. It is registered by event id like a snooze, which is what notify/US-000062 relies on to cancel it.
* The scheduled copy of the notification has `startTime == originalStartTime`, so a join chosen after snoozes still joins at the real start; `snoozeCount` is left untouched.
* The action runs on the FX thread (the clipboard fallback needs it) and uses the same `JoinMeeting` as the Join button.
* Menu items are hidden, not removed, so the menu is built once: snooze items follow `canSnooze`, the separator and the join item follow the link.
* Behaviour change in notify/US-000009: with the snoozes used up and a joinable link, the Snooze button is no longer hidden; its menu only has "Join when it starts". Without a link it is hidden as before.
* Without a scheduler (nothing configured) choosing the item just closes the overlay, as a snooze does.

