package eu.algites.lib.common.object.change;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Weak, identity-based listener registry. Owners of a subscription must retain
 * their listener strongly for as long as they want to receive notifications.
 * No cross-thread synchronization is implied by this helper.
 *
 * @param <CE> event type
 */
public final class AIcChangeListenersManager<CE extends AIiChangeEvent>
        implements AIiChangeObservable<CE> {
    private static final ThreadLocal<Integer> NOTIFICATION_DEPTH = new ThreadLocal<>();

    /** Prevents a callback from launching a second mutation in the same thread. */
    public static void requireMutationAllowed() {
        if (NOTIFICATION_DEPTH.get() != null)
            throw new IllegalStateException("Mutation during change listener notification");
    }

    private void notifyListeners(CE aEvent, boolean aBefore) {
        Integer previous = NOTIFICATION_DEPTH.get();
        NOTIFICATION_DEPTH.set(previous == null ? 1 : previous + 1);
        try {
            AIxChangeNotificationException failures = null;
            for (var listener : snapshot()) {
                try {
                    if (aBefore) listener.beforeChange(aEvent);
                    else listener.afterChange(aEvent);
                } catch (RuntimeException error) {
                    if (aBefore) {
                        if (error instanceof AIxChangeRejectedException || error instanceof IllegalStateException)
                            throw error;
                        throw new AIxChangeRejectedException("Change rejected by beforeChange listener: "
                                + error.getMessage(), error);
                    }
                    if (failures == null) failures = new AIxChangeNotificationException(
                            "One or more afterChange listeners failed; mutation was already committed", error);
                    else failures.addSuppressed(error);
                }
            }
            if (failures != null) throw failures;
        } finally {
            if (previous == null) NOTIFICATION_DEPTH.remove();
            else NOTIFICATION_DEPTH.set(previous);
        }
    }

    private final ReferenceQueue<AIiChangeListener<? super CE>> queue = new ReferenceQueue<>();
    private final List<WeakReference<AIiChangeListener<? super CE>>> listeners = new ArrayList<>();

    private void cleanup() {
        Reference<? extends AIiChangeListener<? super CE>> cleared;
        while ((cleared = queue.poll()) != null) listeners.remove(cleared);
        listeners.removeIf(ref -> ref.get() == null);
    }

    @Override public void addChangeListener(AIiChangeListener<? super CE> aListener) {
        Objects.requireNonNull(aListener, "listener");
        cleanup();
        for (var ref : listeners) if (ref.get() == aListener) return;
        listeners.add(new WeakReference<>(aListener, queue));
    }

    @Override public void removeChangeListener(AIiChangeListener<? super CE> aListener) {
        Objects.requireNonNull(aListener, "listener");
        cleanup();
        listeners.removeIf(ref -> ref.get() == aListener);
    }

    private List<AIiChangeListener<? super CE>> snapshot() {
        cleanup();
        var result = new ArrayList<AIiChangeListener<? super CE>>(listeners.size());
        for (var ref : listeners) {
            var listener = ref.get();
            if (listener != null) result.add(listener);
        }
        return result;
    }

    /** Invokes every live validation listener before publication. */
    public void beforeChange(CE aEvent) {
        notifyListeners(aEvent, true);
    }

    /** Invokes every live notification listener after publication. */
    public void afterChange(CE aEvent) {
        notifyListeners(aEvent, false);
    }
}
