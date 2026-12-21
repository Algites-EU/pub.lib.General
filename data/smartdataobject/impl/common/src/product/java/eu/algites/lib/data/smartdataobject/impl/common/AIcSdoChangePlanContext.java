package eu.algites.lib.data.smartdataobject.impl.common;

import java.util.IdentityHashMap;
import java.util.Map;

/** Thread-confined overlay of staged raw writes, used only while validating
 * beforeChange callbacks. Indexed SDO key getters can inspect the complete
 * proposed state rather than one intermediate mutation at a time. */
final class AIcSdoChangePlanContext {
    private static final Object UNPLANNED = new Object();
    private static final ThreadLocal<IdentityHashMap<Object, Map<String, Object>>> CURRENT = new ThreadLocal<>();

    private static final ThreadLocal<IdentityHashMap<Object, java.util.List<?>>> COLLECTIONS = new ThreadLocal<>();

    private static final ThreadLocal<IdentityHashMap<Object, Runnable>> REFRESH = new ThreadLocal<>();

    private AIcSdoChangePlanContext() { }

    static final class Scope implements AutoCloseable {
        private final IdentityHashMap<Object, Map<String, Object>> previous;
        private final IdentityHashMap<Object, java.util.List<?>> previousCollections;
        private final IdentityHashMap<Object, Runnable> previousRefresh;
        private Scope(IdentityHashMap<Object, Map<String, Object>> old, IdentityHashMap<Object, java.util.List<?>> oldCollections,
                IdentityHashMap<Object, Runnable> aOldRefresh) { previous = old; previousCollections = oldCollections; previousRefresh = aOldRefresh; }
        @Override public void close() {
            if (previous == null) CURRENT.remove();
            else CURRENT.set(previous);
            if (previousCollections == null) COLLECTIONS.remove();
            else COLLECTIONS.set(previousCollections);
            if (previousRefresh == null) REFRESH.remove();
            else REFRESH.set(previousRefresh);
        }
    }

    static Scope activate(IdentityHashMap<Object, Map<String, Object>> changes) {
        return activate(changes, new IdentityHashMap<>());
    }

    static Scope activate(IdentityHashMap<Object, Map<String, Object>> changes, IdentityHashMap<Object, java.util.List<?>> collections) {
        return activate(changes, collections, null);
    }

    static Scope activate(IdentityHashMap<Object, Map<String, Object>> changes,
            IdentityHashMap<Object, java.util.List<?>> collections, IdentityHashMap<Object, Runnable> aRefresh) {
        var previous = CURRENT.get();
        var previousCollections = COLLECTIONS.get();
        var locPreviousRefresh = REFRESH.get();
        CURRENT.set(changes);
        COLLECTIONS.set(collections);
        if (aRefresh == null) REFRESH.remove(); else REFRESH.set(aRefresh);
        return new Scope(previous, previousCollections, locPreviousRefresh);
    }

    static Object prospective(Object owner, String field) {
        var context = CURRENT.get();
        if (context == null) return UNPLANNED;
        var fields = projectedFields(owner);
        if (!fields.containsKey(field)) return UNPLANNED;
        Object value = fields.get(field);
        return AIcSmartDataObject.isRawEmptySentinel(value) ? "" : value;
    }

    static boolean active() { return CURRENT.get() != null; }

    static Map<String,Object> projectedFields(Object aOwner) {
        var locContext = CURRENT.get();
        if (aOwner instanceof AIcSmartDataObject<?,?> locSdo) aOwner = locSdo.storageOwner();
        return locContext == null ? Map.of() : locContext.getOrDefault(aOwner, Map.of());
    }

    static java.util.List<?> members(Object aOwner) {
        var locContext = COLLECTIONS.get();
        if (locContext != null && locContext.containsKey(aOwner)) return locContext.get(aOwner);
        return new java.util.ArrayList<>((java.util.Collection<?>) aOwner);
    }

    static void deferIndexRefresh(Object aOwner, Runnable aInvalidate) {
        var locRefresh = REFRESH.get();
        if (locRefresh != null) locRefresh.put(aOwner, aInvalidate);
    }

    static boolean hasPlannedValue(Object value) { return value != UNPLANNED; }
}
