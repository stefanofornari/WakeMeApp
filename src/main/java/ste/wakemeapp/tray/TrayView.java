package ste.wakemeapp.tray;

/** What {@link Tray} needs from the native tray / menu bar icon. */
interface TrayView {

    /** Puts the icon in the tray. */
    void show();

    /** Whether the icon carries the exclamation mark. */
    void setAlert(boolean alert);

    void setTooltip(String tooltip);

    /** The text of the read-only item that closes the menu ("Last update: 16:49"). */
    void setLastUpdate(String text);

    /** The text of the read-only item above the last-update one ("Next meeting: 16:49 – Title"). */
    void setNextMeeting(String text);

    /** Removes the icon. */
    void close();
}
