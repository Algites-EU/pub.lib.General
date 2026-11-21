package eu.algites.lib.common.object.cloning;

import java.lang.reflect.Array;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;
import java.util.function.BiFunction;

/**
 * Operation-scoped, identity-aware cloning support for SDOs and arbitrary clients.
 * Only the outermost invocation creates/removes the thread-local context. A
 * context must not be shared across concurrently executing threads. Custom graph
 * nodes must register their clone before recursively cloning their fields.
 */
public final class AIsDeepCloneUtils {
    private static final ThreadLocal<AIiDeepCloneContext> CONTEXT = new ThreadLocal<>();
    private AIsDeepCloneUtils() { }

    /** @return current operation context or null when not cloning */
    public static AIiDeepCloneContext getCurrentContext() { return CONTEXT.get(); }

    /**
     * Deep-clones an object with the standard context factory.
     * @param aObjectToClone non-null clone root
     * @param <T> concrete input type to preserve
     * @return cloned root of precisely the same concrete class
     */
    public static <T extends AIiDeeplyCloneable<?>> T executeDeepCloningWithContext(T aObjectToClone) {
        return executeDeepCloningWithContext(null, aObjectToClone);
    }

    /**
     * Deep-clones an object using an optional context factory at the outermost call.
     * Nested calls reuse the current context and do not evaluate the factory.
     * Thread-local state is always removed even when cloning throws an exception.
     * @param aContextFactory optional factory; null or a null result uses the default
     * @param aObjectToClone non-null source
     * @param <T> concrete input type
     * @return cloned object preserving the exact runtime class of the source
     */
    public static <T extends AIiDeeplyCloneable<?>> T executeDeepCloningWithContext(
            Supplier<? extends AIiDeepCloneContext> aContextFactory, T aObjectToClone) {
        Objects.requireNonNull(aObjectToClone, "aObjectToClone");
        AIiDeepCloneContext context = CONTEXT.get();
        if (context != null) return checkedClone(aObjectToClone, aObjectToClone.deepCloneWithContext(context));
        context = aContextFactory == null ? null : aContextFactory.get();
        if (context == null) context = createDefaultDeepCloneContext();
        CONTEXT.set(context);
        try {
            return checkedClone(aObjectToClone, aObjectToClone.deepCloneWithContext(context));
        } finally {
            CONTEXT.remove();
        }
    }

    /**
     * Creates the standard identity-aware clone context for a new operation.
     * @return fresh context retaining source and clone objects strongly
     */
    private static AIiDeepCloneContext createDefaultDeepCloneContext() {
        return new AIcDeepCloneContext();
    }

    /**
     * Checks the exact runtime class without using user-defined equals/hashCode.
     * @param aOriginal source object
     * @param aCloned proposed clone
     * @param <T> expected source type
     * @return the clone with the same runtime class as the original
     * @throws IllegalStateException for a null or differently typed result
     */
    @SuppressWarnings("unchecked")
    public static <T> T checkedClone(T aOriginal, Object aCloned) {
        Objects.requireNonNull(aOriginal, "aOriginal");
        Class<?> expected = aOriginal.getClass();
        Class<?> actual = aCloned == null ? null : aCloned.getClass();
        if (expected != actual) throw new IllegalStateException(
                "Cloning returned an object of an unexpected class. Expected: "
                + expected.getName() + ", actual: " + (actual == null ? "null" : actual.getName()));
        return (T) aCloned;
    }

    /**
     * Returns an already allocated clone or null. The original must not have
     * been registered with a null clone.
     * @param aOriginal source object
     * @param aContext operation context
     * @return recorded clone or null
     */
    public static Object findClone(Object aOriginal, AIiDeepCloneContext aContext) {
        AIiDeepCloneEntry entry = Objects.requireNonNull(aContext, "context")
                .getClonedObjects().get(aOriginal);
        return entry == null ? null : entry.getClonedObject();
    }

    /**
     * Records one newly allocated clone before visiting its children.
     * Registering the same original with a different clone is an error.
     * @param aOriginal source object
     * @param aClone target object
     * @param aContext operation context
     */
    public static void registerClone(Object aOriginal, Object aClone, AIiDeepCloneContext aContext) {
        Objects.requireNonNull(aOriginal, "original");
        Objects.requireNonNull(aClone, "clone");
        IdentityHashMap<Object, AIiDeepCloneEntry> map =
                Objects.requireNonNull(aContext, "context").getClonedObjects();
        AIiDeepCloneEntry existing = map.get(aOriginal);
        if (existing != null && existing.getClonedObject() != aClone)
            throw new IllegalStateException("Original was registered with a different clone: "
                    + aOriginal.getClass().getName());
        if (existing == null) map.put(aOriginal, new AIcDeepCloneEntry(aOriginal, aClone));
    }

    private static final Class<?> SET_FROM_MAP_CLASS =
            Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>()).getClass();

    private static boolean isSetFromMap(Set<?> set) {
        return set.getClass() == SET_FROM_MAP_CLASS;
    }

    /**
     * Set implementation avoiding mutable-element hash caching during cloning.
     * Equality uses the usual Set member comparison unless the source was a
     * Collections.newSetFromMap, treated as an identity collection. Java does
     * not expose the backing map kind for that wrapper; a nonidentity backing
     * map is therefore an explicit limitation of this heuristic.
     */
    private static final class GraphCloneSet<E> extends AbstractSet<E> {
        private final List<E> elements = new ArrayList<>();
        private final boolean identity;

        private GraphCloneSet(boolean identity) { this.identity = identity; }

        @Override public boolean contains(Object candidate) {
            for (Object value : elements)
                if (identity ? value == candidate : Objects.equals(value, candidate))
                    return true;
            return false;
        }

        @Override public boolean add(E value) {
            if (contains(value)) return false;
            elements.add(value);
            return true;
        }

        @Override public Iterator<E> iterator() { return elements.iterator(); }
        @Override public int size() { return elements.size(); }
    }

    /**
     * Clones a supported graph node while preserving identity across containers.
     * Ordinary immutable/scalar values and unsupported mutable objects are shared.
     * Hash collection keys must maintain their hash after insertion; mutable keys
     * participating in hash-dependent cycles cannot be guaranteed safe.
     * @param aValue value to clone
     * @param aContext operation context
     * @return a graph-aware clone where supported, otherwise original reference
     */
    public static Object deepCloneValue(Object aValue, AIiDeepCloneContext aContext) {
        return deepCloneValue(aValue, aContext, AIsDeepCloneUtils::deepCloneValue);
    }

    /**
     * Recursively clones supported containers using the supplied child handler.
     * An SDO supplies its overridable deepCloneValue hook as the child handler,
     * so application-specific types inside nested collections are supported too.
     * The handler must preserve and register clone identity for custom types.
     *
     * @param aValue source graph node
     * @param aContext active operation context
     * @param aCloneChild handler invoked for each nested container member
     * @return cloned supported graph node or shared unsupported reference
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Object deepCloneValue(Object aValue, AIiDeepCloneContext aContext,
            BiFunction<Object, AIiDeepCloneContext, Object> aCloneChild) {
        Objects.requireNonNull(aCloneChild, "aCloneChild");
        if (aValue == null) return null;
        Object already = findClone(aValue, aContext);
        if (already != null) return already;
        if (aValue instanceof AIiDeeplyCloneable<?> deep) {
            Object clone = checkedClone(aValue, deep.deepCloneWithContext(aContext));
            return clone;
        }
        if (aValue.getClass().isArray()) {
            int len = Array.getLength(aValue);
            Object clone = Array.newInstance(aValue.getClass().getComponentType(), len);
            registerClone(aValue, clone, aContext);
            if (aValue.getClass().getComponentType().isPrimitive()) {
                System.arraycopy(aValue, 0, clone, 0, len);
            } else {
                for (int i = 0; i < len; i++)
                    Array.set(clone, i, aCloneChild.apply(Array.get(aValue, i), aContext));
            }
            return clone;
        }
        if (aValue instanceof List<?> source) {
            List clone = new ArrayList(source.size());
            registerClone(aValue, clone, aContext);
            for (Object value : source) clone.add(aCloneChild.apply(value, aContext));
            return clone;
        }
        if (aValue instanceof Map<?, ?> source) {
            Map clone = new LinkedHashMap();
            registerClone(aValue, clone, aContext);
            for (Map.Entry<?, ?> entry : source.entrySet())
                clone.put(aCloneChild.apply(entry.getKey(), aContext), aCloneChild.apply(entry.getValue(), aContext));
            return clone;
        }
        if (aValue instanceof Set<?> source) {
            /* Hashing an incompletely cloned member (for example a List that
             * reaches the owning SDO through a Map) corrupts ordinary HashSet
             * buckets. A list-backed Set avoids hashing during construction
             * and remains searchable even after graph members are completed.
             * Collections.newSetFromMap is commonly identity-backed; its
             * private backing map is not introspectable through public APIs.
             */
            Set clone = new GraphCloneSet(isSetFromMap(source));
            registerClone(aValue, clone, aContext);
            for (Object value : source) clone.add(aCloneChild.apply(value, aContext));
            return clone;
        }
        if (aValue instanceof AIiCloneable<?> shallow) {
            Object clone = checkedClone(aValue, shallow.clone());
            registerClone(aValue, clone, aContext);
            return clone;
        }
        return aValue;
    }
}
