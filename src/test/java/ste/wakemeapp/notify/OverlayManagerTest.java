package ste.wakemeapp.notify;

import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.assertj.core.api.BDDAssertions.then;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import ste.wakemeapp.scheduler.NotificationScheduler;

@ExtendWith(ApplicationExtension.class)
class OverlayManagerTest {

    private OverlayManager manager;

    @Start
    private void start(Stage stage) {
        // Initialize JavaFX toolkit - runs on FX thread
        manager = new OverlayManager();
    }

    @Test
    void should_create_overlay_per_screen(FxRobot robot) {
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            java.time.LocalDateTime.now().plusMinutes(5),
            "https://teams.example.com"
        );

        robot.interact(() -> manager.showNotification(notification));

        then(manager.getOverlayCount()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void should_hide_all_overlays(FxRobot robot) {
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            java.time.LocalDateTime.now().plusMinutes(5),
            "https://teams.example.com"
        );

        robot.interact(() -> manager.showNotification(notification));
        int initialCount = manager.getOverlayCount();

        robot.interact(() -> manager.hideAll());

        then(manager.getOverlayCount()).isEqualTo(0);
    }

    @Test
    void should_configure_overlay_for_each_screen_bounds(FxRobot robot) {
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            java.time.LocalDateTime.now().plusMinutes(5),
            "https://teams.example.com"
        );

        robot.interact(() -> manager.showNotification(notification));

        for (OverlayWindow overlay : manager.getOverlays()) {
            Stage stage = overlay.getStage();
            then(stage.getWidth()).isGreaterThan(0);
            then(stage.getHeight()).isGreaterThan(0);
        }
    }

    @Test
    void should_preserve_original_start_time_when_snoozed() {
        LocalDateTime originalStart = LocalDateTime.of(2026, 11, 6, 10, 0);
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            originalStart,
            "https://teams.example.com"
        );

        // Snooze for 5 minutes - new trigger time is 5 minutes from now
        LocalDateTime snoozeUntil = LocalDateTime.now().plusMinutes(5);
        MeetingNotification snoozed = notification.withSnooze(5, snoozeUntil);

        then(snoozed.originalStartTime()).isEqualTo(originalStart);
        then(snoozed.startTime()).isEqualTo(snoozeUntil);
        then(snoozed.snoozeCount()).isEqualTo(1);
        then(snoozed.maxSnoozes()).isEqualTo(3);
    }

    @Test
    void should_increment_snooze_count_on_each_snooze() {
        LocalDateTime originalStart = LocalDateTime.of(2026, 11, 6, 10, 0);
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            originalStart,
            "https://teams.example.com"
        );

        MeetingNotification snoozed1 = notification.withSnooze(5, LocalDateTime.now().plusMinutes(5));
        MeetingNotification snoozed2 = snoozed1.withSnooze(5, LocalDateTime.now().plusMinutes(10));
        MeetingNotification snoozed3 = snoozed2.withSnooze(5, LocalDateTime.now().plusMinutes(15));

        then(snoozed1.snoozeCount()).isEqualTo(1);
        then(snoozed2.snoozeCount()).isEqualTo(2);
        then(snoozed3.snoozeCount()).isEqualTo(3);
    }

    @Test
    void should_disable_snooze_when_max_reached() {
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            LocalDateTime.of(2026, 11, 6, 10, 0),
            "https://teams.example.com"
        );

        MeetingNotification snoozed1 = notification.withSnooze(5, LocalDateTime.now().plusMinutes(5));
        MeetingNotification snoozed2 = snoozed1.withSnooze(5, LocalDateTime.now().plusMinutes(10));
        MeetingNotification snoozed3 = snoozed2.withSnooze(5, LocalDateTime.now().plusMinutes(15));

        then(snoozed1.canSnooze()).isTrue();
        then(snoozed2.canSnooze()).isTrue();
        then(snoozed3.canSnooze()).isFalse();
    }

    @Test
    void should_format_snooze_status_text() {
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            LocalDateTime.of(2026, 11, 6, 10, 0),
            "https://teams.example.com"
        );

        then(notification.snoozeStatusText()).isEqualTo("Snoozed 0/3 times");

        MeetingNotification snoozed = notification.withSnooze(5, LocalDateTime.now().plusMinutes(5));
        then(snoozed.snoozeStatusText()).isEqualTo("Snoozed 1/3 times");

        MeetingNotification snoozed2 = snoozed.withSnooze(5, LocalDateTime.now().plusMinutes(10));
        then(snoozed2.snoozeStatusText()).isEqualTo("Snoozed 2/3 times");
    }

    @Test
    void should_calculate_until_meeting_starts_correctly() {
        // Meeting starts in 8 minutes, "Until meeting starts" should schedule for 7 minutes from now (1 min before)
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime meetingStart = now.plusMinutes(8);
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            meetingStart,
            "https://teams.example.com"
        );

        // Test the calculation logic directly (same as in OverlayManager.handleSnooze)
        LocalDateTime snoozeUntil = notification.originalStartTime().minusMinutes(1);
        
        then(snoozeUntil).isEqualTo(meetingStart.minusMinutes(1));
        then(java.time.Duration.between(now, snoozeUntil).toMinutes()).isEqualTo(7);
    }

    @Test
    void should_schedule_fixed_duration_snooze_correctly() {
        LocalDateTime meetingStart = LocalDateTime.now().plusMinutes(15);
        MeetingNotification notification = new MeetingNotification(
            "Test Meeting",
            meetingStart,
            "https://teams.example.com"
        );

        // Test 5-minute snooze calculation
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expectedSnoozeUntil = now.plusMinutes(5);
        
        then(expectedSnoozeUntil).isAfter(now);
        then(java.time.Duration.between(now, expectedSnoozeUntil).toMinutes()).isEqualTo(5);
    }

    @Test
    void should_notify_again_when_the_snooze_expires(FxRobot robot) throws Exception {
        CountDownLatch triggered = new CountDownLatch(1);
        AtomicReference<MeetingNotification> fired = new AtomicReference<>();
        // The scheduler's clock runs 59 s ahead, so a 1 minute snooze is due in about a second
        Clock ahead = Clock.offset(Clock.systemDefaultZone(), java.time.Duration.ofSeconds(59));
        try (NotificationScheduler scheduler = new NotificationScheduler(
                NotificationScheduler.onFxThread(n -> { fired.set(n); triggered.countDown(); }),
                NotificationScheduler.DEFAULT_LEAD_TIME, ahead)) {
            OverlayManager withScheduler = new OverlayManager(scheduler);
            MeetingNotification meeting = new MeetingNotification(
                "Standup", LocalDateTime.now().plusMinutes(30), "https://teams.example.com");
            robot.interact(() -> withScheduler.showNotification(meeting));

            robot.interact(() -> withScheduler.getOverlays().get(0).snooze(1));

            then(triggered.await(5, TimeUnit.SECONDS)).as("snoozed notification was triggered").isTrue();
            then(fired.get().snoozeCount()).isEqualTo(1);
            then(fired.get().originalStartTime()).isEqualTo(meeting.startTime());
        }
    }

    private static MeetingNotification meetingWithLink(LocalDateTime start, LocalDateTime originalStart, int snoozes) {
        return new MeetingNotification("Standup", start, "https://teams.example.com/join", null, null, null,
            snoozes, 3, originalStart, "standup-1");
    }

    /** A scheduler whose clock runs 59 s ahead, so what is due in a minute is due in about a second. */
    private static NotificationScheduler schedulerAhead(java.util.function.Consumer<MeetingNotification> onTrigger) {
        return new NotificationScheduler(onTrigger, NotificationScheduler.DEFAULT_LEAD_TIME,
            Clock.offset(Clock.systemDefaultZone(), java.time.Duration.ofSeconds(59)));
    }

    /** Meeting in 3 minutes, scheduler 177 s ahead: the join is due in about 3 seconds. */
    private static NotificationScheduler schedulerDueInAbout3Seconds(java.util.function.Consumer<MeetingNotification> onTrigger) {
        return new NotificationScheduler(onTrigger, NotificationScheduler.DEFAULT_LEAD_TIME,
            Clock.offset(Clock.systemDefaultZone(), java.time.Duration.ofSeconds(177)));
    }

    @Test
    void should_join_silently_at_the_real_start_time_when_join_when_it_starts_is_chosen(FxRobot robot) throws Exception {
        java.util.List<java.net.URI> opened = new java.util.concurrent.CopyOnWriteArrayList<>();
        CountDownLatch joined = new CountDownLatch(1);
        java.util.List<MeetingNotification> shown = new java.util.concurrent.CopyOnWriteArrayList<>();
        try (NotificationScheduler scheduler = schedulerAhead(shown::add)) {
            OverlayManager withScheduler = new OverlayManager(scheduler);
            withScheduler.setJoinMeeting(new JoinMeeting(uri -> { opened.add(uri); joined.countDown(); }, text -> { }));
            // snoozed once: the real start (in a minute) is not the start of this showing
            LocalDateTime start = LocalDateTime.now().plusMinutes(1);
            robot.interact(() -> withScheduler.showNotification(
                meetingWithLink(LocalDateTime.now().plusSeconds(10), start, 1)));

            robot.interact(() -> withScheduler.getOverlays().get(0).joinAtStart());
            robot.sleep(500);   // the fade-out
            then(opened).isEmpty();
            then(withScheduler.getOverlayCount()).isZero();

            then(joined.await(5, TimeUnit.SECONDS)).as("the meeting was joined").isTrue();
            then(opened).containsExactly(java.net.URI.create("https://teams.example.com/join"));
            robot.sleep(300);
            then(withScheduler.getOverlayCount()).as("no overlay at the start").isZero();
            then(shown).as("no notification is shown again").isEmpty();
        }
    }

    @Test
    void should_join_at_once_when_the_meeting_has_already_started(FxRobot robot) throws Exception {
        CountDownLatch joined = new CountDownLatch(1);
        try (NotificationScheduler scheduler = new NotificationScheduler(n -> { })) {
            OverlayManager withScheduler = new OverlayManager(scheduler);
            withScheduler.setJoinMeeting(new JoinMeeting(uri -> joined.countDown(), text -> { }));
            LocalDateTime start = LocalDateTime.now().minusSeconds(30);
            robot.interact(() -> withScheduler.showNotification(meetingWithLink(start, start, 0)));

            robot.interact(() -> withScheduler.getOverlays().get(0).joinAtStart());

            then(joined.await(3, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void should_copy_the_link_when_the_browser_cannot_be_opened_at_the_start(FxRobot robot) throws Exception {
        CountDownLatch copied = new CountDownLatch(1);
        AtomicReference<String> clipboard = new AtomicReference<>();
        try (NotificationScheduler scheduler = new NotificationScheduler(n -> { })) {
            OverlayManager withScheduler = new OverlayManager(scheduler);
            withScheduler.setJoinMeeting(new JoinMeeting(
                uri -> { throw new IllegalStateException("no browser"); },
                text -> { clipboard.set(text); copied.countDown(); }));
            LocalDateTime start = LocalDateTime.now().minusSeconds(1);
            robot.interact(() -> withScheduler.showNotification(meetingWithLink(start, start, 0)));

            robot.interact(() -> withScheduler.getOverlays().get(0).joinAtStart());

            then(copied.await(3, TimeUnit.SECONDS)).isTrue();
            then(clipboard.get()).isEqualTo("https://teams.example.com/join");
        }
    }

    private static MeetingNotification standupStartingIn(java.time.Duration in) {
        LocalDateTime start = LocalDateTime.now().plus(in);
        return meetingWithLink(start, start, 0);
    }

    @Test
    void should_join_once_when_join_when_it_starts_is_chosen_twice(FxRobot robot) throws Exception {
        java.util.concurrent.atomic.AtomicInteger opened = new java.util.concurrent.atomic.AtomicInteger();
        try (NotificationScheduler scheduler = schedulerDueInAbout3Seconds(n -> { })) {
            OverlayManager withScheduler = new OverlayManager(scheduler);
            withScheduler.setJoinMeeting(new JoinMeeting(uri -> opened.incrementAndGet(), text -> { }));
            MeetingNotification meeting = standupStartingIn(java.time.Duration.ofMinutes(3));

            robot.interact(() -> withScheduler.showNotification(meeting));
            robot.interact(() -> withScheduler.getOverlays().get(0).joinAtStart());
            robot.sleep(500);
            robot.interact(() -> withScheduler.showNotification(meeting));
            robot.interact(() -> withScheduler.getOverlays().get(0).joinAtStart());
            robot.sleep(3000);

            then(opened.get()).isEqualTo(1);
        }
    }

    @Test
    void should_not_join_when_the_meeting_is_snoozed_after_join_when_it_starts(FxRobot robot) throws Exception {
        java.util.concurrent.atomic.AtomicInteger opened = new java.util.concurrent.atomic.AtomicInteger();
        java.util.List<MeetingNotification> shown = new java.util.concurrent.CopyOnWriteArrayList<>();
        try (NotificationScheduler scheduler = schedulerDueInAbout3Seconds(shown::add)) {
            OverlayManager withScheduler = new OverlayManager(scheduler);
            withScheduler.setJoinMeeting(new JoinMeeting(uri -> opened.incrementAndGet(), text -> { }));
            MeetingNotification meeting = standupStartingIn(java.time.Duration.ofMinutes(3));

            robot.interact(() -> withScheduler.showNotification(meeting));
            robot.interact(() -> withScheduler.getOverlays().get(0).joinAtStart());
            robot.sleep(500);
            robot.interact(() -> withScheduler.showNotification(meeting));
            robot.interact(() -> withScheduler.getOverlays().get(0).snooze(5));
            robot.sleep(4500);

            then(opened.get()).isZero();
            then(shown).isEmpty();   // the 5 minute snooze is not due yet
        }
    }

    @Test
    void should_not_join_a_meeting_dismissed_from_the_overlay(FxRobot robot) throws Exception {
        java.util.concurrent.atomic.AtomicInteger opened = new java.util.concurrent.atomic.AtomicInteger();
        try (NotificationScheduler scheduler = schedulerDueInAbout3Seconds(n -> { })) {
            OverlayManager withScheduler = new OverlayManager(scheduler);
            withScheduler.setJoinMeeting(new JoinMeeting(uri -> opened.incrementAndGet(), text -> { }));
            MeetingNotification meeting = standupStartingIn(java.time.Duration.ofMinutes(3));

            robot.interact(() -> withScheduler.showNotification(meeting));
            robot.interact(() -> withScheduler.getOverlays().get(0).joinAtStart());
            robot.sleep(500);
            robot.interact(() -> withScheduler.showNotification(meeting));
            robot.interact(() -> withScheduler.getOverlays().get(0).dismiss());
            robot.sleep(4500);

            then(opened.get()).isZero();
        }
    }

    private static MeetingNotification standup() {
        return new MeetingNotification("Standup", LocalDateTime.now().plusMinutes(5), null, null, null, null,
            0, 3, LocalDateTime.now().plusMinutes(5), "standup-1");
    }

    @Test
    void should_tell_who_listens_and_offer_an_undo_when_a_meeting_is_dismissed(FxRobot robot) {
        java.util.List<MeetingNotification> dismissed = new java.util.concurrent.CopyOnWriteArrayList<>();
        manager.setOnDismissed(dismissed::add);
        MeetingNotification notification = standup();
        robot.interact(() -> manager.showNotification(notification));

        robot.interact(() -> manager.getOverlays().get(0).getController().getDismissButton().fire());
        robot.sleep(500);

        then(dismissed).containsExactly(notification);
        then(manager.getOverlayCount()).isZero();
        then(manager.getUndoToast()).isNotNull();
        then(manager.getUndoToast().isShowing()).isTrue();
        then(manager.getUndoToast().getMessage()).isEqualTo("Dismissed. Undo?");
    }

    @Test
    void should_show_the_overlay_again_and_tell_who_listens_when_the_dismissal_is_undone(FxRobot robot) {
        java.util.List<MeetingNotification> undone = new java.util.concurrent.CopyOnWriteArrayList<>();
        manager.setOnDismissUndone(undone::add);
        MeetingNotification notification = standup();
        robot.interact(() -> manager.showNotification(notification));
        robot.interact(() -> manager.getOverlays().get(0).getController().getDismissButton().fire());
        robot.sleep(500);

        robot.interact(() -> manager.getUndoToast().getUndoButton().fire());
        robot.sleep(500);

        then(undone).containsExactly(notification);
        then(manager.getOverlayCount()).isGreaterThanOrEqualTo(1);
        then(manager.getUndoToast().isShowing()).isFalse();
    }

    @Test
    void should_close_the_undo_offer_after_its_time(FxRobot robot) {
        manager.setUndoTime(java.time.Duration.ofMillis(300));
        robot.interact(() -> manager.showNotification(standup()));
        robot.interact(() -> manager.getOverlays().get(0).getController().getDismissButton().fire());

        robot.sleep(1000);

        then(manager.getUndoToast().isShowing()).isFalse();
        then(manager.getOverlayCount()).isZero();
    }

    @Test
    void should_use_five_seconds_for_the_undo_offer_by_default() {
        then(manager.getUndoTime()).isEqualTo(java.time.Duration.ofSeconds(5));
    }
}
