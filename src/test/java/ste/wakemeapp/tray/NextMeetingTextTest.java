package ste.wakemeapp.tray;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.BDDAssertions.then;

class NextMeetingTextTest {

    private static final Clock NOW = Clock.fixed(Instant.parse("2026-11-19T15:00:00Z"), ZoneId.of("Europe/Rome"));

    private static String text(String title, String start) {
        return NextMeetingText.of(Optional.of(new NextMeeting(title, LocalDateTime.parse(start))), NOW, Locale.UK);
    }

    @Test
    void should_show_a_dash_when_there_is_no_next_meeting() {
        then(NextMeetingText.of(Optional.empty(), NOW, Locale.UK)).isEqualTo("Next meeting: \u2014");
    }

    @Test
    void should_show_only_the_time_for_a_meeting_today() {
        then(text("Weekly sync", "2026-11-19T16:49:00")).isEqualTo("Next meeting: 16:49 \u2013 Weekly sync");
    }

    @Test
    void should_show_the_date_for_a_meeting_on_another_day() {
        then(text("Weekly sync", "2026-11-20T16:49:00")).isEqualTo("Next meeting: 20 Nov, 16:49 \u2013 Weekly sync");
    }

    @Test
    void should_cut_a_long_title_at_25_characters_with_an_ellipsis() {
        then(text("0123456789012345678901234567890", "2026-11-19T16:49:00"))
            .isEqualTo("Next meeting: 16:49 \u2013 0123456789012345678901234\u2026");
    }

    @Test
    void should_not_cut_a_title_of_25_characters() {
        then(text("0123456789012345678901234", "2026-11-19T16:49:00"))
            .isEqualTo("Next meeting: 16:49 \u2013 0123456789012345678901234");
    }
}
