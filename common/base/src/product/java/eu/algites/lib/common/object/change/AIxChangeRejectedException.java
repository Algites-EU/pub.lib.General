package eu.algites.lib.common.object.change;

/** An expected rejection before a mutation has been committed. Unchecked so typed setters
 * and generated Java data-object interfaces need not declare checked exceptions. */
public class AIxChangeRejectedException extends IllegalArgumentException {
    public AIxChangeRejectedException(String message) { super(message); }
    public AIxChangeRejectedException(String message, Throwable cause) { super(message, cause); }
}
