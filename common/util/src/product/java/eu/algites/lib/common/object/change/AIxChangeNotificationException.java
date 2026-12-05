package eu.algites.lib.common.object.change;

/** An observer failed AFTER publication; the data was changed and must not be rolled back.
 * Other observers are still notified. Additional failures are suppressed. */
public class AIxChangeNotificationException extends RuntimeException {
    public AIxChangeNotificationException(String message, Throwable cause) { super(message, cause); }
}
