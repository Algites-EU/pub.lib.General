package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIiKeyDefinition;
import eu.algites.lib.common.list.AIiMultiMappedList;
import eu.algites.lib.common.list.AIcdBoundedListValidationIssue;
import eu.algites.lib.common.list.AInBoundsMutationPolicy;
import java.util.AbstractList;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Writable, live indexed-list view bound to one SDO field. Reading an absent
 * field never installs storage. All first writes are validated on a detached
 * indexed candidate and committed through the ordinary SDO field setter.
 * No-op operations and failures leave an absent field absent.
 *
 * <p>Key-map views are resolved by stable key-definition ID on every access,
 * so an already obtained map follows replacement of the containing field.
 * Map removal operates through the current indexed list, preserving all its
 * indexes and tracked membership. This class does not synchronize concurrent
 * writers, and external mutation of key properties remains unsupported.</p>
 *
 * @param <V> non-null stored element type
 */
public final class AIcSdoLazyMultiMappedList<V> extends AbstractList<V>
        implements AIiMultiMappedList<V> {
    private final Supplier<? extends AIiMultiMappedList<V>> currentSource;
    private final Supplier<? extends AIiMultiMappedList<V>> emptyFactory;
    private final Consumer<AIiMultiMappedList<V>> attach;
    private final Supplier<Boolean> isPresent;
    private final IdentityHashMap<AIiKeyDefinition<V, ?>, Map<?, ?>> keyMaps =
            new IdentityHashMap<>();
    private Map<?, ?> oneKeyMap;

    /**
     * Binds an indexed writable view to the current field and its schema indexes.
     * The source must supply a non-null prototype for an absent field; the empty
     * factory must return a distinct, empty list with equivalent bounds/indexes.
     *
     * @param aCurrentSource non-mutating supplier of the current indexed list
     * @param aEmptyFactory supplier of fresh, detached indexed candidates
     * @param aAttach validates and installs a candidate on the owning SDO
     * @param aIsPresent raw field-presence test independent of null contents
     */
    public AIcSdoLazyMultiMappedList(
            Supplier<? extends AIiMultiMappedList<V>> aCurrentSource,
            Supplier<? extends AIiMultiMappedList<V>> aEmptyFactory,
            Consumer<AIiMultiMappedList<V>> aAttach,
            Supplier<Boolean> aIsPresent) {
        currentSource = Objects.requireNonNull(aCurrentSource, "aCurrentSource");
        emptyFactory = Objects.requireNonNull(aEmptyFactory, "aEmptyFactory");
        attach = Objects.requireNonNull(aAttach, "aAttach");
        isPresent = Objects.requireNonNull(aIsPresent, "aIsPresent");
    }

    /** @return current indexed list, including the uninstalled empty prototype */
    private AIiMultiMappedList<V> current() {
        AIiMultiMappedList<V> list = Objects.requireNonNull(currentSource.get(), "Current indexed list");
        if (list == this) throw new IllegalStateException("An indexed field cannot reference its view");
        return list;
    }

    /** {@inheritDoc} */
    @Override public V get(int aIndex) { return current().get(aIndex); }
    /** {@inheritDoc} */
    @Override public int size() { return current().size(); }
    /** {@inheritDoc} */
    @Override public Integer getMinSize() { return current().getMinSize(); }
    /** {@inheritDoc} */
    @Override public Integer getMaxSize() { return current().getMaxSize(); }
    /** {@inheritDoc} */
    @Override public AInBoundsMutationPolicy getMutationPolicy() { return current().getMutationPolicy(); }
    /** {@inheritDoc} */
    @Override public boolean isValid() { return current().isValid(); }
    /** {@inheritDoc} */
    @Override public List<AIcdBoundedListValidationIssue> getValidationIssues() {
        return List.copyOf(current().getValidationIssues());
    }
    /** {@inheritDoc} */
    @Override public boolean isDynamicKeyDefsList() { return current().isDynamicKeyDefsList(); }
    /** {@inheritDoc} */
    @Override public AIiKeyDefinition<V, ?> keyDefinition(String aId) { return current().keyDefinition(aId); }
    /** {@inheritDoc} */
    @Override public int getKeyCount() { return current().getKeyCount(); }

    /**
     * Applies a transactional change. An empty result on an absent field is
     * not attached; all indexed constraints are validated before publication.
     *
     * @param aChange non-null edit callback on a detached value sequence
     */
    @Override public void modifyAtomically(Consumer<List<V>> aChange) {
        Objects.requireNonNull(aChange, "aChange");
        if (isPresent.get()) {
            current().modifyAtomically(aChange);
            modCount++;
            return;
        }
        AIiMultiMappedList<V> candidate = Objects.requireNonNull(emptyFactory.get(), "Indexed candidate");
        if (!candidate.isEmpty()) throw new IllegalStateException("Indexed candidate must initially be empty");
        candidate.modifyAtomically(aChange);
        if (!candidate.isEmpty()) {
            attach.accept(candidate);
            modCount++;
        }
    }

    /** {@inheritDoc} */
    @Override public void add(int aIndex, V aValue) {
        modifyAtomically(values -> values.add(aIndex, aValue));
    }
    /** {@inheritDoc} */
    @Override public V set(int aIndex, V aValue) {
        V previous = get(aIndex);
        modifyAtomically(values -> values.set(aIndex, aValue));
        return previous;
    }
    /** {@inheritDoc} */
    @Override public V remove(int aIndex) {
        V previous = get(aIndex);
        modifyAtomically(values -> values.remove(aIndex));
        return previous;
    }
    /** {@inheritDoc} */
    @Override public boolean addAll(int aIndex, Collection<? extends V> aValues) {
        List<V> copied = new ArrayList<>(Objects.requireNonNull(aValues, "aValues"));
        if (aIndex < 0 || aIndex > size()) throw new IndexOutOfBoundsException(aIndex);
        if (copied.isEmpty()) return false;
        modifyAtomically(values -> values.addAll(aIndex, copied));
        return true;
    }
    /** {@inheritDoc} */
    @Override protected void removeRange(int aStart, int aEnd) {
        modifyAtomically(values -> values.subList(aStart, aEnd).clear());
    }
    /** {@inheritDoc} */
    @Override public void clear() { modifyAtomically(List::clear); }
    /** {@inheritDoc} */
    @Override public boolean removeIf(Predicate<? super V> aPredicate) {
        Objects.requireNonNull(aPredicate, "aPredicate");
        final boolean[] changed = {false};
        modifyAtomically(values -> changed[0] = values.removeIf(aPredicate));
        return changed[0];
    }
    /** {@inheritDoc} */
    @Override public void replaceAll(UnaryOperator<V> aOperator) {
        Objects.requireNonNull(aOperator, "aOperator");
        modifyAtomically(values -> values.replaceAll(aOperator));
    }
    /** {@inheritDoc} */
    @Override public void sort(java.util.Comparator<? super V> aComparator) {
        modifyAtomically(values -> values.sort(aComparator));
    }

    /** {@inheritDoc} */
    @Override public <K> Map<K, List<V>> mapByKeyType(AIiKeyDefinition<V, K> aDefinition) {
        Objects.requireNonNull(aDefinition, "aDefinition");
        current().mapByKeyType(aDefinition);
        @SuppressWarnings("unchecked")
        Map<K, List<V>> cached = (Map<K, List<V>>) keyMaps.get(aDefinition);
        if (cached != null) return cached;
        String id = aDefinition.getId();
        Map<K, List<V>> map = liveKeyMap(() -> current().mapByKeyId(id));
        keyMaps.put(aDefinition, map);
        return map;
    }

    /**
     * Builds a live index map without exposing the current storage identity.
     * The view permits removal and clear, but rejects insertion just like the
     * ordinary multi-mapped index map.
     *
     * @param aSource current key-map supplier, resolved upon every access
     * @param <K> key type of this index
     * @return stable wrapper for the requested indexed map
     */
    private <K> Map<K, List<V>> liveKeyMap(Supplier<Map<K, List<V>>> aSource) {
        Map<K, List<V>> map = new AbstractMap<>() {
            private Map<K, List<V>> source() { return aSource.get(); }
            @Override public List<V> get(Object key) { return source().get(key); }
            @Override public boolean containsKey(Object key) { return source().containsKey(key); }
            @Override public int size() { return source().size(); }
            @Override public List<V> remove(Object key) {
                if (!isPresent.get()) return source().get(key);
                Map<K, List<V>> live = source();
                if (!live.containsKey(key)) return null;
                List<V> removed = live.remove(key);
                modCount++;
                return removed;
            }
            @Override public void clear() {
                if (!isPresent.get() || source().isEmpty()) return;
                source().clear();
                modCount++;
            }
            @Override public Set<Entry<K, List<V>>> entrySet() {
                return new AbstractSet<>() {
                    @Override public int size() { return source().size(); }
                    @Override public Iterator<Entry<K, List<V>>> iterator() {
                        Iterator<K> keys = new ArrayList<>(source().keySet()).iterator();
                        return new Iterator<>() {
                            private K last;
                            private boolean removable;
                            @Override public boolean hasNext() { return keys.hasNext(); }
                            @Override public Entry<K, List<V>> next() {
                                last = keys.next();
                                removable = true;
                                return new SimpleImmutableEntry<>(last, source().get(last));
                            }
                            @Override public void remove() {
                                if (!removable) throw new IllegalStateException("No key to remove");
                                if (isPresent.get()) {
                                    source().remove(last);
                                    modCount++;
                                }
                                removable = false;
                            }
                        };
                    }
                };
            }
        };
        return map;
    }

    /** {@inheritDoc} */
    @Override public <K> Map<K, List<V>> getOneKeyMap() {
        current().getOneKeyMap();
        @SuppressWarnings("unchecked")
        Map<K, List<V>> cached = (Map<K, List<V>>) oneKeyMap;
        if (cached != null) return cached;
        Map<K, List<V>> map = liveKeyMap(() -> current().getOneKeyMap());
        oneKeyMap = map;
        return map;
    }

    /** {@inheritDoc} */
    @Override public void addKeyDefinition(AIiKeyDefinition<V, ?> aDefinition) {
        if (isPresent.get()) { current().addKeyDefinition(aDefinition); return; }
        AIiMultiMappedList<V> candidate = emptyFactory.get();
        candidate.addKeyDefinition(aDefinition);
        attach.accept(candidate);
    }
    /** {@inheritDoc} */
    @Override public boolean removeKeyDefinition(String aId) {
        if (isPresent.get()) return current().removeKeyDefinition(aId);
        AIiMultiMappedList<V> candidate = emptyFactory.get();
        if (!candidate.removeKeyDefinition(aId)) return false;
        attach.accept(candidate);
        return true;
    }
    /** {@inheritDoc} */
    @Override public void clearKeyDefinitions() {
        if (isPresent.get()) { current().clearKeyDefinitions(); return; }
        AIiMultiMappedList<V> candidate = emptyFactory.get();
        int previous = candidate.getKeyCount();
        candidate.clearKeyDefinitions();
        if (previous != 0) attach.accept(candidate);
    }
    /** {@inheritDoc} */
    @Override public AIiMultiMappedList<V> copyRange(int aFrom, int aTo) {
        return current().copyRange(aFrom, aTo);
    }
}
