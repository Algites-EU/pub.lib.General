package eu.algites.lib.data.smartdataobject.impl.common;

import java.util.IdentityHashMap;
import java.util.Map;

/** Thread-confined overlay of staged raw writes, used only while validating
 * beforeChange callbacks. Indexed SDO key getters can inspect the complete
 * proposed state rather than one intermediate mutation at a time. */
final class AIcSdoChangePlanContext {
    private static final Object UNPLANNED = new Object();
    private static final ThreadLocal<IdentityHashMap<Object, Map<String, Object>>> CURRENT = new ThreadLocal<>();

    private AIcSdoChangePlanContext() { }

    static final class Scope implements AutoCloseable {
        private final IdentityHashMap<Object, Map<String, Object>> previous;
        private Scope(IdentityHashMap<Object, Map<String, Object>> old) { previous = old; }
        @Override public void close() {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
        }
    }

    static Scope activate(IdentityHashMap<Object, Map<String, Object>> changes) {
        var previous = CURRENT.get();
        CURRENT.set(changes);
        return new Scope(previous);
    }

    static Object prospective(Object owner, String field) {
        var context = CURRENT.get();
        if (context == null) return UNPLANNED;
        var fields = context.get(owner);
        if (fields == null || !fields.containsKey(field)) return UNPLANNED;
        Object value = fields.get(field);
        return AIcSmartDataObject.isRawEmptySentinel(value) ? "" : value;
    }

    static boolean hasPlannedValue(Object value) { return value != UNPLANNED; }
}
