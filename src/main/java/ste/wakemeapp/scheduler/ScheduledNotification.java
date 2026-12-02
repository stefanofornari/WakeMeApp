package ste.wakemeapp.scheduler;

import java.time.LocalDateTime;
import java.util.concurrent.ScheduledFuture;
import ste.wakemeapp.notify.MeetingNotification;

/** Handle for a notification registered with a {@link NotificationScheduler}. */
public final class ScheduledNotification {

    private final MeetingNotification notification;
    private final LocalDateTime triggerTime;
    private final ScheduledFuture<?> future;
    private final boolean join;

    ScheduledNotification(MeetingNotification notification, LocalDateTime triggerTime, ScheduledFuture<?> future,
                          boolean join) {
        this.join = join;
        this.notification = notification;
        this.triggerTime = triggerTime;
        this.future = future;
    }

    public MeetingNotification notification() {
        return notification;
    }

    /** When the notification is due: the meeting start minus the lead time. */
    public LocalDateTime triggerTime() {
        return triggerTime;
    }

    /** Whether this joins the meeting at its start instead of showing a notification. */
    public boolean isJoin() {
        return join;
    }

    public boolean isCancelled() {
        return future.isCancelled();
    }

    /** Whether it has fired or been cancelled. */
    boolean isDone() {
        return future.isDone();
    }

    /** Prevents the notification from firing if it has not fired yet. */
    public void cancel() {
        future.cancel(false);
    }
}
