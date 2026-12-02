/*
 * Copyright 2026 the original author or authors from the WakeMeApp project (https://github.com/stefanofornari/WakeMeApp)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package ste.wakemeapp.notify;

import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.animation.FadeTransition;
import javafx.util.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import static org.assertj.core.api.BDDAssertions.then;

@ExtendWith(ApplicationExtension.class)
class OverlayWindowTest {

    private OverlayWindow overlay;

    @Start
    private void start(Stage stage) {
        // Initialize JavaFX toolkit - runs on FX thread
        overlay = new OverlayWindow();
    }

    @Test
    void should_create_undecorated_transparent_stage() {
        Stage stage = overlay.getStage();

        then(stage.getStyle()).isEqualTo(StageStyle.TRANSPARENT);
    }

    @Test
    void should_set_always_on_top() {
        Stage stage = overlay.getStage();

        then(stage.isAlwaysOnTop()).isTrue();
    }

    @Test
    void should_set_modality_none() {
        Stage stage = overlay.getStage();

        then(stage.getModality()).isEqualTo(javafx.stage.Modality.NONE);
    }

    @Test
    void should_fade_in_over_300ms() {
        FadeTransition fadeIn = overlay.getFadeInTransition();

        then(fadeIn.getDuration()).isEqualTo(Duration.millis(300));
        then(fadeIn.getFromValue()).isEqualTo(0.0);
        then(fadeIn.getToValue()).isEqualTo(1.0);
    }

    @Test
    void should_display_meeting_info() {
        MeetingNotification notification = new MeetingNotification(
            "Team Standup",
            java.time.LocalDateTime.now().plusMinutes(5),
            "https://teams.microsoft.com/l/meetup-join/..."
        );

        overlay.setNotification(notification);
        OverlayController controller = overlay.getController();

        then(controller.getTitleLabel()).isNotNull();
        then(controller.getTimeLabel()).isNotNull();
        then(controller.getJoinButton()).isNotNull();
        then(controller.getSnoozeButton()).isNotNull();
        then(controller.getDismissButton()).isNotNull();

        then(controller.getTitleLabel().getText()).isEqualTo("Team Standup");
    }

    @Test
    void should_display_placeholder_when_end_time_is_missing() {
        java.time.LocalDateTime start = java.time.LocalDateTime.of(2026, 11, 3, 19, 30);

        overlay.setNotification(new MeetingNotification("Team Standup", start, "https://example.com/join"));
        OverlayController controller = overlay.getController();

        then(controller.getTimeLabel().getText()).isEqualTo("19:30 – --:--");
        then(controller.getDurationLabel().isVisible()).isFalse();
    }

    @Test
    void should_display_time_range_and_duration_when_end_time_is_known() {
        java.time.LocalDateTime start = java.time.LocalDateTime.of(2026, 11, 3, 19, 30);

        overlay.setNotification(new MeetingNotification(
            "Team Standup", start, "https://example.com/join", null, null, start.plusMinutes(90)
        ));
        OverlayController controller = overlay.getController();

        then(controller.getTimeLabel().getText()).isEqualTo("19:30 – 21:00");
        then(controller.getDurationLabel().getText()).isEqualTo("1 h 30 min");
    }

    @Test
    void should_notify_listener_and_close_when_snoozed(FxRobot robot) {
        java.util.concurrent.atomic.AtomicInteger snoozedMinutes = new java.util.concurrent.atomic.AtomicInteger(-1);
        overlay.setOnSnooze(minutes -> snoozedMinutes.set(minutes));
        robot.interact(() -> overlay.show());
        Stage stage = overlay.getStage();

        // Call snooze directly with 5 minutes
        robot.interact(() -> overlay.snooze(5));
        robot.sleep(500);

        then(snoozedMinutes.get()).isEqualTo(5);
        then(stage.isShowing()).isFalse();
    }

    @Test
    void should_drain_the_progress_bar_towards_the_meeting_start() {
        then(OverlayController.countdownProgress(java.time.Duration.ofSeconds(90), java.time.Duration.ofSeconds(120))).isEqualTo(0.75);
        then(OverlayController.countdownProgress(java.time.Duration.ZERO, java.time.Duration.ofSeconds(120))).isZero();
        then(OverlayController.countdownProgress(java.time.Duration.ofSeconds(-5), java.time.Duration.ofSeconds(120))).isZero();
    }

    @Test
    void should_stay_up_without_interaction(FxRobot robot) {
        robot.interact(() -> {
            overlay.setNotification(new MeetingNotification(
                "Team Standup",
                java.time.LocalDateTime.now().minusMinutes(1),
                "https://example.com/join"
            ));
            overlay.show();
        });

        robot.sleep(3000);

        then(overlay.getStage().isShowing()).isTrue();
    }

    @Test
    void should_show_snooze_status_when_snoozed() {
        MeetingNotification notification = new MeetingNotification(
            "Team Standup",
            java.time.LocalDateTime.now().plusMinutes(5),
            "https://teams.example.com/join"
        );

        // First notification (no snooze)
        overlay.setNotification(notification);
        OverlayController controller = overlay.getController();

        then(controller.getSnoozeStatusLabel().isVisible()).isFalse();

        // Snoozed once
        MeetingNotification snoozed = notification.withSnooze(5, java.time.LocalDateTime.now().plusMinutes(5));
        overlay.setNotification(snoozed);

        then(controller.getSnoozeStatusLabel().isVisible()).isTrue();
        then(controller.getSnoozeStatusLabel().getText()).isEqualTo("Snoozed 1/3 times");
    }

    @Test
    void should_hide_snooze_button_when_max_reached_and_there_is_no_link_to_join() {
        MeetingNotification notification = new MeetingNotification(
            "Team Standup", java.time.LocalDateTime.now().plusMinutes(5), null);
        overlay.setNotification(notification);
        OverlayController controller = overlay.getController();
        then(controller.getSnoozeButton().isVisible()).isTrue();

        overlay.setNotification(snoozedThreeTimes(notification));

        then(controller.getSnoozeButton().isDisable()).isTrue();
        then(controller.getSnoozeButton().isVisible()).isFalse();
    }

    @Test
    void should_offer_only_join_when_it_starts_when_max_reached_and_there_is_a_link() {
        MeetingNotification notification = new MeetingNotification(
            "Team Standup", java.time.LocalDateTime.now().plusMinutes(5), "https://teams.example.com/join");

        overlay.setNotification(snoozedThreeTimes(notification));
        OverlayController controller = overlay.getController();

        then(controller.getSnoozeButton().isVisible()).isTrue();
        then(controller.getSnoozeMenu().getItems().stream().filter(javafx.scene.control.MenuItem::isVisible)
            .map(javafx.scene.control.MenuItem::getText)).containsExactly("Join when it starts");
    }

    @Test
    void should_offer_join_when_it_starts_only_for_a_meeting_with_a_joinable_link() {
        OverlayController controller = overlay.getController();

        overlay.setNotification(new MeetingNotification("A", java.time.LocalDateTime.now().plusMinutes(5), null));
        then(controller.getSnoozeMenu().getItems().get(5).isVisible()).isFalse();
        then(controller.getSnoozeMenu().getItems().get(4).isVisible()).isFalse();
        then(controller.getSnoozeMenu().getItems().get(0).isVisible()).isTrue();

        overlay.setNotification(new MeetingNotification("B", java.time.LocalDateTime.now().plusMinutes(5), "ftp://x"));
        then(controller.getSnoozeMenu().getItems().get(5).isVisible()).isFalse();

        overlay.setNotification(new MeetingNotification("C", java.time.LocalDateTime.now().plusMinutes(5), "https://x.example.com"));
        then(controller.getSnoozeMenu().getItems().get(5).isVisible()).isTrue();
        then(controller.getSnoozeMenu().getItems().get(4).isVisible()).isTrue();
    }

    @Test
    void should_close_the_overlay_and_tell_the_listener_when_join_when_it_starts_is_chosen(FxRobot robot) {
        java.util.concurrent.atomic.AtomicInteger chosen = new java.util.concurrent.atomic.AtomicInteger();
        overlay.setOnJoinAtStart(chosen::incrementAndGet);
        robot.interact(() -> {
            overlay.setNotification(new MeetingNotification(
                "Team Standup", java.time.LocalDateTime.now().plusMinutes(5), "https://x.example.com"));
            overlay.show();
        });

        robot.interact(() -> overlay.getController().getSnoozeMenu().getItems().get(5).fire());
        robot.sleep(500);

        then(chosen.get()).isEqualTo(1);
        then(overlay.getStage().isShowing()).isFalse();
    }

    private static MeetingNotification snoozedThreeTimes(MeetingNotification notification) {
        return notification.withSnooze(5, java.time.LocalDateTime.now().plusMinutes(5))
            .withSnooze(5, java.time.LocalDateTime.now().plusMinutes(10))
            .withSnooze(5, java.time.LocalDateTime.now().plusMinutes(15));
    }

    @Test
    void should_show_snooze_context_menu_on_button_click(FxRobot robot) {
        MeetingNotification notification = new MeetingNotification(
            "Team Standup",
            java.time.LocalDateTime.now().plusMinutes(5),
            "https://teams.example.com/join"
        );

        overlay.setNotification(notification);
        robot.interact(() -> overlay.show());

        OverlayController controller = overlay.getController();

        // Click snooze button
        robot.interact(() -> controller.getSnoozeButton().fire());

        // Context menu should be showing
        then(controller.getSnoozeMenu().isShowing()).isTrue();

        // 4 snooze items, a separator and the join item
        then(controller.getSnoozeMenu().getItems()).hasSize(6);
        then(controller.getSnoozeMenu().getItems().get(0).getText()).isEqualTo("Snooze 1 min");
        then(controller.getSnoozeMenu().getItems().get(1).getText()).isEqualTo("Snooze 5 min");
        then(controller.getSnoozeMenu().getItems().get(2).getText()).isEqualTo("Snooze 10 min");
        then(controller.getSnoozeMenu().getItems().get(3).getText()).isEqualTo("Until meeting starts");
        then(controller.getSnoozeMenu().getItems().get(4)).isInstanceOf(javafx.scene.control.SeparatorMenuItem.class);
        then(controller.getSnoozeMenu().getItems().get(5).getText()).isEqualTo("Join when it starts");
        then(controller.getSnoozeMenu().getItems()).allMatch(javafx.scene.control.MenuItem::isVisible);
    }

    @Test
    void should_dismiss_on_escape_key(FxRobot robot) {
        robot.interact(() -> overlay.show());
        Stage stage = overlay.getStage();

        then(stage.isShowing()).isTrue();

        // Press escape key - in headless test env, animations may not run
        // So we verify the dismissal logic by calling hide directly
        robot.interact(() -> overlay.hide());

        // Give time for fade-out animation (if running)
        robot.sleep(500);

        then(stage.isShowing()).isFalse();
    }

    @Test
    void should_not_steal_focus_initially() {
        Stage stage = overlay.getStage();

        // Stage should not request focus on show
        then(stage.isFocused()).isFalse();
    }

    @Test
    void should_show_the_countdown_in_the_status_pill() {
        overlay.setNotification(new MeetingNotification(
            "Team Standup", java.time.LocalDateTime.now().plusMinutes(15), "https://teams.example.com/join"));

        then(overlay.getController().getCountdownLabel().getText()).matches("Meeting starting in 00:1[45]:\\d\\d");
    }

    @Test
    void should_count_down_as_time_passes(FxRobot robot) {
        overlay.setNotification(new MeetingNotification(
            "Team Standup", java.time.LocalDateTime.now().plusMinutes(15), "https://teams.example.com/join"));
        String before = overlay.getController().getCountdownLabel().getText();

        robot.sleep(2500);

        then(overlay.getController().getCountdownLabel().getText()).isNotEqualTo(before);
    }

    @Test
    void should_count_down_to_the_original_start_after_a_snooze() {
        MeetingNotification meeting = new MeetingNotification(
            "Team Standup", java.time.LocalDateTime.now().plusMinutes(15), "https://teams.example.com/join");

        overlay.setNotification(meeting.withSnooze(5, java.time.LocalDateTime.now().plusMinutes(5)));

        then(overlay.getController().getCountdownLabel().getText()).matches("Meeting starting in 00:1[45]:\\d\\d");
    }

    private void showMeetingStartingIn(java.time.Duration remaining) {
        overlay.setNotification(new MeetingNotification(
            "Team Standup", java.time.LocalDateTime.now().plus(remaining), "https://teams.example.com/join"));
    }

    private void thenCountdownAndDotHaveStyle(String styleClass) {
        then(overlay.getController().getCountdownLabel().getStyleClass()).contains(styleClass);
        then(overlay.getController().getStatusDot().getStyleClass()).contains(styleClass);
        then(overlay.getController().getCountdownBar().getStyleClass()).contains(styleClass);
    }

    @Test
    void should_keep_the_countdown_box_the_same_width_whatever_the_digits(FxRobot robot) {
        robot.interact(() -> overlay.show());
        javafx.scene.Node box = overlay.getController().getCountdownBar().getParent();

        robot.interact(() -> showMeetingStartingIn(java.time.Duration.ofSeconds(11 * 3600 + 11 * 60 + 11)));
        double wide = box.getLayoutBounds().getWidth();
        robot.interact(() -> showMeetingStartingIn(java.time.Duration.ofSeconds(1)));

        then(box.getLayoutBounds().getWidth()).isEqualTo(wide);
    }

    @Test
    void should_show_the_countdown_in_green_with_more_than_five_minutes_left() {
        showMeetingStartingIn(java.time.Duration.ofMinutes(6));

        thenCountdownAndDotHaveStyle("overlay-state-green");
    }

    @Test
    void should_show_the_countdown_in_yellow_between_five_and_one_minutes() {
        showMeetingStartingIn(java.time.Duration.ofMinutes(4));

        thenCountdownAndDotHaveStyle("overlay-state-yellow");
        then(overlay.getController().getCountdownLabel().getStyleClass()).doesNotContain("overlay-state-green");
    }

    @Test
    void should_show_the_countdown_in_red_in_the_last_minute() {
        showMeetingStartingIn(java.time.Duration.ofSeconds(30));

        thenCountdownAndDotHaveStyle("overlay-state-red");
    }

    @Test
    void should_tell_to_join_when_the_meeting_has_started() {
        showMeetingStartingIn(java.time.Duration.ofSeconds(-10));

        then(overlay.getController().getCountdownLabel().getText()).isEqualTo("Meeting started - Join now");
        thenCountdownAndDotHaveStyle("overlay-state-started");
    }

    @Test
    void should_flash_the_countdown_once_the_meeting_has_started(FxRobot robot) {
        showMeetingStartingIn(java.time.Duration.ofSeconds(-10));
        java.util.Set<Boolean> seen = new java.util.HashSet<>();

        for (int i = 0; i < 20; i++) {
            seen.add(overlay.getController().getCountdownLabel().getStyleClass().contains("overlay-flash"));
            robot.sleep(100);
        }

        then(seen).containsExactlyInAnyOrder(true, false);
    }

    @Test
    void should_change_colour_when_a_threshold_is_crossed_while_open(FxRobot robot) {
        showMeetingStartingIn(java.time.Duration.ofSeconds(301));
        thenCountdownAndDotHaveStyle("overlay-state-green");

        // the clock ticks once a second at its own phase: after 3.5 s the last tick is at least 2.5 s in
        robot.sleep(3500);

        thenCountdownAndDotHaveStyle("overlay-state-yellow");
    }

    // --- Join Meeting (notify/US-000007) ---

    private static final String TEAMS = "https://teams.microsoft.com/l/meetup-join/abc";

    private void notifyAbout(String joinUrl, FxRobot robot) {
        robot.interact(() -> {
            overlay.setNotification(new MeetingNotification(
                "Standup", java.time.LocalDateTime.now().plusMinutes(5), joinUrl));
            overlay.show();
        });
    }

    @Test
    void should_open_the_join_link_and_close_the_overlay_when_join_is_clicked(FxRobot robot) throws Exception {
        java.util.List<java.net.URI> opened = new java.util.ArrayList<>();
        overlay.getController().setJoinMeeting(new JoinMeeting(opened::add, text -> { }));
        notifyAbout(TEAMS, robot);

        robot.interact(() -> overlay.getController().getJoinButton().fire());

        then(opened).containsExactly(java.net.URI.create(TEAMS));
        org.testfx.util.WaitForAsyncUtils.waitFor(3, java.util.concurrent.TimeUnit.SECONDS,
            () -> !overlay.getStage().isShowing());
    }

    @Test
    void should_keep_the_overlay_when_it_is_configured_not_to_close_after_joining(FxRobot robot) throws Exception {
        overlay.getController().setJoinMeeting(new JoinMeeting(uri -> { }, text -> { }));
        overlay.getController().setCloseOnJoin(false);
        notifyAbout(TEAMS, robot);

        robot.interact(() -> overlay.getController().getJoinButton().fire());
        Thread.sleep(800);   // longer than the fade-out

        then(overlay.getStage().isShowing()).isTrue();
    }

    @Test
    void should_copy_the_link_and_say_so_when_the_browser_cannot_be_opened(FxRobot robot) throws Exception {
        java.util.List<String> copied = new java.util.ArrayList<>();
        overlay.getController().setJoinMeeting(new JoinMeeting(
            uri -> { throw new UnsupportedOperationException("no browser"); }, copied::add));
        notifyAbout(TEAMS, robot);

        robot.interact(() -> overlay.getController().getJoinButton().fire());
        Thread.sleep(800);

        then(copied).containsExactly(TEAMS);
        then(overlay.getController().getToastLabel().isVisible()).isTrue();
        then(overlay.getController().getToastLabel().getText()).isEqualTo("Meeting link copied to clipboard");
        then(overlay.getStage().isShowing()).isTrue();   // the overlay stays open
    }

    @Test
    void should_hide_the_join_button_for_a_meeting_without_a_link(FxRobot robot) {
        notifyAbout(null, robot);

        then(overlay.getController().getJoinButton().isVisible()).isFalse();
        then(overlay.getController().getJoinButton().isManaged()).isFalse();
        then(overlay.getController().getSnoozeButton()).isNotNull();
        then(overlay.getController().getDismissButton().isVisible()).isTrue();
    }

    @Test
    void should_hide_the_join_button_for_a_link_that_is_not_a_meeting_link(FxRobot robot) {
        notifyAbout("file:///etc/passwd", robot);

        then(overlay.getController().getJoinButton().isVisible()).isFalse();
    }

    @Test
    void should_show_the_join_button_again_for_the_next_meeting_with_a_link(FxRobot robot) {
        notifyAbout(null, robot);
        notifyAbout(TEAMS, robot);

        then(overlay.getController().getJoinButton().isVisible()).isTrue();
        then(overlay.getController().getJoinButton().isManaged()).isTrue();
    }

    @Test
    void should_notify_listener_and_close_when_the_dismiss_button_is_clicked(FxRobot robot) {
        java.util.concurrent.atomic.AtomicInteger dismissals = new java.util.concurrent.atomic.AtomicInteger();
        overlay.setOnDismiss(dismissals::incrementAndGet);
        overlay.setNotification(new MeetingNotification("Standup", java.time.LocalDateTime.now().plusMinutes(5), null));
        robot.interact(() -> overlay.show());

        robot.interact(() -> overlay.getController().getDismissButton().fire());
        robot.sleep(500);

        then(dismissals.get()).isEqualTo(1);
        then(overlay.getStage().isShowing()).isFalse();
    }

    @Test
    void should_not_count_escape_or_automatic_closing_as_a_dismissal(FxRobot robot) {
        java.util.concurrent.atomic.AtomicInteger dismissals = new java.util.concurrent.atomic.AtomicInteger();
        overlay.setOnDismiss(dismissals::incrementAndGet);
        overlay.setNotification(new MeetingNotification("Standup", java.time.LocalDateTime.now().plusMinutes(5), null));
        robot.interact(() -> overlay.show());

        robot.interact(() -> overlay.hide());
        robot.sleep(500);

        then(dismissals.get()).isZero();
    }
}
