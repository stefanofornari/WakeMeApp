package ste.wakemeapp.tray;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Optional;

/** The text of the next-meeting item of the tray menu and of the tray tooltip. */
final class NextMeetingText {

    static final String PREFIX = "Next meeting: ";
    static final String NONE = PREFIX + "\u2014";
    static final int MAX_TITLE = 25;

    private NextMeetingText() {
    }

    /**
     * "Next meeting: 16:49 – Title" if it starts today (the clock's day), "Next meeting: 20 Nov, 16:49 – Title"
     * if another day, "Next meeting: \u2014" if there is none. A title over 25 characters is cut with an ellipsis.
     * The formats are those of {@code locale}.
     */
    static String of(Optional<NextMeeting> next, Clock clock, Locale locale) {
        if (next.isEmpty()) {
            return NONE;
        }
        LocalDateTime start = next.get().start();
        String time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(start);
        String when = start.toLocalDate().equals(LocalDate.now(clock))
            ? time
            : DateTimeFormatter.ofLocalizedPattern("MMMd").withLocale(locale).format(start) + ", " + time;
        String title = next.get().title() == null ? "" : next.get().title();
        if (title.length() > MAX_TITLE) {
            title = title.substring(0, MAX_TITLE) + "\u2026";
        }
        return PREFIX + when + " \u2013 " + title;
    }
}
