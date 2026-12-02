# Notes for notify/US-000062 — Keep a Pending Join Consistent with the Meeting

## Decisions
* Cancellation by dismissal, calendar cancellation or move needed no new code: the join is registered by event id like a snooze, so the poller's `forget` → `NotificationScheduler.cancelAll` already drops it. The new tests pin this down. `undoDismiss` only restores what the poller knew, never a join.
* `ScheduledNotification.isJoin()` lets `cancelAll` tell, at INFO, that a pending join was cancelled; the poller's own message says why the meeting no longer applies.
* Replacement and the overlay's own dismissal are handled in `OverlayManager` (map of pending joins, key: event id, or title + start for a meeting without one), since the poller does not see snoozes or a join chosen twice. This also covers `--now` and the test notification.
* Quitting needs nothing: the scheduler's `close()` drops everything and nothing is persisted.
