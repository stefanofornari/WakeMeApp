package ste.wakemeapp.tray;

import java.time.LocalDateTime;

/** The meeting the tray shows as the next one. */
public record NextMeeting(String title, LocalDateTime start) {
}
