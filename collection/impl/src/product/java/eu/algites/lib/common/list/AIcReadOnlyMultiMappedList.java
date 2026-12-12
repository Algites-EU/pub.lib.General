package eu.algites.lib.common.list;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Live read-only view of a multi-key bounded list. Key-map removal, index
 * registration and every other mutation are prohibited, including mutations
 * through map entries or their grouped lists. The original list remains
 * writable through references held outside this wrapper.
 *
 * @param <V> element type
 */
public class AIcReadOnlyMultiMappedList<V> extends AIcReadOnlyBoundedList<V>
        implements AIiMultiMappedList<V> {
    private final Supplier<? extends AIiMultiMappedList<V>> delegateSupplier;

    /**
     * Creates a read-only view retaining the original key-definition identities.
     * @param aDelegate non-null indexed list
     */
    public AIcReadOnlyMultiMappedList(AIiMultiMappedList<V> aDelegate) {
        super(aDelegate);
        Objects.requireNonNull(aDelegate, "aDelegate");
        delegateSupplier = () -> aDelegate;
    }

    /**
     * Wraps a field-backed list that may be replaced or materialized after the
     * view is created; indexes are resolved by stable key-definition ID.
     *
     * @param aSupplier non-null, non-mutating source of a non-null indexed list
     */
    public AIcReadOnlyMultiMappedList(Supplier<? extends AIiMultiMappedList<V>> aSupplier) {
        super(aSupplier);
        delegateSupplier = Objects.requireNonNull(aSupplier, "aSupplier");
    }

    /** @return current non-null indexed backing collection */
    private AIiMultiMappedList<V> currentIndexed() {
        return Objects.requireNonNull(delegateSupplier.get(), "Current indexed delegate");
    }

    /** {@inheritDoc} */
    @Override public <K> Map<K, List<V>> mapByKeyType(AIiKeyDefinition<V, K> aDefinition) {
        Objects.requireNonNull(aDefinition, "aDefinition");
        String id = aDefinition.getId();
        if (currentIndexed().keyDefinition(id) == null)
            throw new IllegalArgumentException("Unknown indexed key definition: " + id);
        return readonlyLiveMap(() -> currentIndexed().mapByKeyId(id));
    }

    /** {@inheritDoc} */
    @Override public AIiKeyDefinition<V, ?> keyDefinition(String aId) { return currentIndexed().keyDefinition(aId); }
    /** {@inheritDoc} */
    @Override public int getKeyCount() { return currentIndexed().getKeyCount(); }
    /** {@inheritDoc} */
    @Override public boolean isDynamicKeyDefsList() { return currentIndexed().isDynamicKeyDefsList(); }

    /** {@inheritDoc} */
    @Override public <K> Map<K, List<V>> getOneKeyMap() { return readonlyLiveMap(() -> currentIndexed().getOneKeyMap()); }

    /** {@inheritDoc} */
    @Override public void addKeyDefinition(AIiKeyDefinition<V, ?> aDefinition) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public boolean removeKeyDefinition(String aId) { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public void clearKeyDefinitions() { throw notWritable(); }
    /** {@inheritDoc} */
    @Override public AIiMultiMappedList<V> copyRange(int aFrom, int aTo) {
        return new AIcReadOnlyMultiMappedList<>(currentIndexed().copyRange(aFrom, aTo));
    }

    /**
     * Adapts the values of a key-map view without permitting modifications.
     * Subclasses can override this method to wrap mutable SDO members.
     * @param aItems current, possibly freshly calculated group of values
     * @return immutable group, with no mutable list escape
     */
    protected List<V> readonlyValues(List<V> aItems) { return Collections.unmodifiableList(aItems); }

    /**
     * Creates an unmodifiable live map view; unlike a snapshot it reflects
     * later changes made to the original multi-map.
     * @param aSource map view obtained from the underlying list
     * @param <K> key type
     * @return non-mutable map and value-list view
     */
    protected final <K> Map<K, List<V>> readonlyLiveMap(Supplier<Map<K, List<V>>> aSource) {
        Objects.requireNonNull(aSource, "aSource");
        Map<K, List<V>> view = new AbstractMap<>() {
            @Override public List<V> get(Object key) {
                List<V> values = aSource.get().get(key);
                return values == null ? null : readonlyValues(values);
            }
            @Override public boolean containsKey(Object key) { return aSource.get().containsKey(key); }
            @Override public int size() { return aSource.get().size(); }
            @Override public Set<Entry<K, List<V>>> entrySet() {
                Set<Entry<K, List<V>>> entries = new AbstractSet<>() {
                    @Override public int size() { return aSource.get().size(); }
                    @Override public Iterator<Entry<K, List<V>>> iterator() {
                        Iterator<K> keys = aSource.get().keySet().iterator();
                        return new Iterator<>() {
                            @Override public boolean hasNext() { return keys.hasNext(); }
                            @Override public Entry<K, List<V>> next() {
                                K key = keys.next();
                                return new AbstractMap.SimpleImmutableEntry<>(key, readonlyValues(aSource.get().get(key)));
                            }
                        };
                    }
                };
                return Collections.unmodifiableSet(entries);
            }
        };
        return Collections.unmodifiableMap(view);
    }

    private static UnsupportedOperationException notWritable() {
        return new UnsupportedOperationException("Read-only multi-mapped list");
    }
}
