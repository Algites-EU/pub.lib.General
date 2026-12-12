package eu.algites.lib.common.list;

import eu.algites.lib.common.object.change.AIiChangeListener;
import eu.algites.lib.common.object.change.AIiChangeObservable;
import eu.algites.lib.common.object.change.AIcChangeListenersManager;
import eu.algites.lib.common.object.change.AIiPreparedChange;
import eu.algites.lib.common.object.cloning.AIiDeeplyCloneable;
import eu.algites.lib.common.object.cloning.AIiDeepCloneContext;
import eu.algites.lib.common.object.cloning.AIsDeepCloneUtils;
import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.AbstractList;
import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * List-backed, multi-map collection with cached live key views and weakly tracked
 * membership sublists. The original {@code List} order is authoritative, whereas
 * map iteration order is deliberately unspecified. Each key maps to an immutable
 * snapshot list, including when the key is declared unique.
 *
 * <p>All mutations performed through the supported API validate all registered
 * indexes before publishing the new list and its indexes. Unique-key conflicts,
 * missing required keys and extractor failures leave the collection unchanged.
 * An optional missing key is indexed under null, and unique indexes do not
 * enforce uniqueness for that null group. Extractors
 * must be pure; their external side effects cannot be rolled back. No implicit
 * locking or thread safety is provided.</p>
 *
 * <p>The implementation keeps one entry token per occurrence, so tracked sublists
 * can distinguish duplicate value objects. Parent insertion does not change
 * their membership, and removal through the parent, any map or another sublist
 * removes the corresponding occurrence from every active membership view.
 * {@code subList} remains a backed view but intentionally has stronger semantics
 * than Java's usual positional-range view following parent modifications.</p>
 *
 * <p>Fixed definitions cannot be changed after construction. Dynamic-definition lists
 * may add/remove definitions atomically. In particular,
 * key properties on stored objects and extracted key objects must not be mutated
 * while inserted. Clients violating that contract may see stale keys or
 * undefined lookup behavior; the container does not observe external mutations.</p>
 *
 * @param <V> non-null type of stored values
 * @author linhart1
 */
public final class AIcMultiMappedList<V> extends AbstractList<V> implements AIiMultiMappedList<V>, AIiDeeplyCloneable<AIcMultiMappedList<V>>,
        AIiChangeObservable<AIcdListChangeEvent<V>> {
    private static final class Entry<V> {
        private final V value;
        private Entry(V value) { this.value = Objects.requireNonNull(value, "value"); }
    }

    private static final class Index<V> {
        private final AIiKeyDefinition<V, ?> definition;
        private Map<Object, List<Entry<V>>> groups = new HashMap<>();
        private Map<?, ?> view;
        private Index(AIiKeyDefinition<V, ?> definition) { this.definition = definition; }
    }

    private final List<Entry<V>> entries = new ArrayList<>();
    private final List<Index<V>> indexes = new ArrayList<>();
    private final IdentityHashMap<AIiKeyDefinition<V, ?>, Index<V>> byDefinition =
        new IdentityHashMap<>();
    private final ReferenceQueue<TrackedSubList> subListQueue = new ReferenceQueue<>();
    private final Set<WeakReference<TrackedSubList>> subLists = new HashSet<>();
    private long mutationVersion;
    private boolean indexesDirty;
    private final AIcChangeListenersManager<AIcdListChangeEvent<V>> changeListenersManager =
            new AIcChangeListenersManager<>();

    @Override public void addChangeListener(
            AIiChangeListener<? super AIcdListChangeEvent<V>> aListener) {
        changeListenersManager.addChangeListener(aListener);
    }

    @Override public void removeChangeListener(
            AIiChangeListener<? super AIcdListChangeEvent<V>> aListener) {
        changeListenersManager.removeChangeListener(aListener);
    }

    /** Marks indexes dirty after a tracked item's key mutation. */
    public void invalidateIndexes() { indexesDirty = true; }

    /** Rebuilds every index, validating all required and unique keys as one unit. */
    private void ensureIndexesCurrent() {
        if (!indexesDirty) return;
        Map<Index<V>, Map<Object, List<Entry<V>>>> fresh = buildIndexes(entries);
        for (Index<V> index : indexes) index.groups = fresh.get(index);
        indexesDirty = false;
        mutationVersion++;
    }
    private final boolean dynamicKeyDefs;
    private final Integer minSize;
    private final Integer maxSize;
    private final AInBoundsMutationPolicy mutationPolicy;


    /**
     * Constructs an initially unindexed, dynamically configurable list.
     * Further key definitions can be added with {@link #addKeyDefinition(AIiKeyDefinition)}.
     */
    public AIcMultiMappedList() { this(true, List.of()); }

    /**
     * Constructs a list with explicitly dynamic or fixed key definitions.
     *
     * @param dynamicKeyDefs true to permit later definition changes; false to freeze them
     * @param definitions initial non-null definitions with unique, nonblank ids
     * @throws NullPointerException if definitions or a member is null
     * @throws IllegalArgumentException if a definition is duplicated
     */
    public AIcMultiMappedList(boolean dynamicKeyDefs,
            Collection<? extends AIiKeyDefinition<V, ?>> definitions) {
        this(null, null, AInBoundsMutationPolicy.PREVENT_WORSENING, dynamicKeyDefs, definitions);
    }

    /**
     * Creates a list with bounds, no initial keys, and dynamic key registration.
     * Bounds affect mutation policy; a new empty list is allowed even if minSize is positive.
     * @param aMinSize inclusive minimum, null for none
     * @param aMaxSize inclusive maximum, null for none
     */
    public AIcMultiMappedList(Integer aMinSize, Integer aMaxSize) {
        this(aMinSize, aMaxSize, AInBoundsMutationPolicy.PREVENT_WORSENING, true, List.of());
    }

    /**
     * Creates an indexed list with the same cardinality policy as AIcBoundedList.
     * @param aMinSize inclusive minimum, null for none
     * @param aMaxSize inclusive maximum, null for none
     * @param aPolicy policy governing changes outside bounds
     * @param dynamicKeyDefs whether key definitions can be added or removed
     * @param definitions initially registered key definitions
     */
    public AIcMultiMappedList(Integer aMinSize, Integer aMaxSize,
            AInBoundsMutationPolicy aPolicy, boolean dynamicKeyDefs,
            Collection<? extends AIiKeyDefinition<V, ?>> definitions) {
        if (aMinSize != null && aMinSize < 0 || aMaxSize != null && aMaxSize < 0 ||
                aMinSize != null && aMaxSize != null && aMinSize > aMaxSize)
            throw new IllegalArgumentException("Invalid list cardinality bounds");
        minSize = aMinSize;
        maxSize = aMaxSize;
        mutationPolicy = Objects.requireNonNull(aPolicy, "Mutation policy");
        this.dynamicKeyDefs = dynamicKeyDefs;
        Objects.requireNonNull(definitions, "definitions");
        for (AIiKeyDefinition<V, ?> definition : definitions) {
            validateDefinition(definition);
            registerDefinition(definition);
        }
    }

    /**
     * Constructs a fixed or dynamic list with supplied vararg definitions.
     *
     * @param dynamicKeyDefs whether registration is enabled
     * @param definitions non-null definitions with unique, nonblank ids
     * @throws NullPointerException if the array or any member is null
     * @throws IllegalArgumentException if a definition is duplicated
     */
    @SafeVarargs
    @SuppressWarnings("varargs")
    public AIcMultiMappedList(boolean dynamicKeyDefs, AIiKeyDefinition<V, ?>... definitions) {
        this(dynamicKeyDefs, List.of(Objects.requireNonNull(definitions, "definitions")));
    }


    /**
     * Constructs a list with a fixed set of independently addressable key maps.
     *
     * @param definitions non-null collection of non-null definitions; each must
     *                    have a non-blank identifier unique in this collection
     * @throws NullPointerException if the collection or a definition is null
     * @throws IllegalArgumentException if identifiers are blank or repeated, or
     *                                  the same definition instance is repeated
     */
    @Deprecated(since = "1.1", forRemoval = false)
    public AIcMultiMappedList(Collection<? extends AIiKeyDefinition<V, ?>> definitions) {
        this(false, definitions);
    }

    /**
     * Creates a detached list preserving key-definition identities, bounds and
     * mutation policy. Indexes are rebuilt rather than shared.
     * @return shallow copy with shared elements and independent indexes/views
     */
    @Override public AIcMultiMappedList<V> clone() {
        AIcMultiMappedList<V> cloned = new AIcMultiMappedList<>(minSize, maxSize,
                mutationPolicy, dynamicKeyDefs,
                indexes.stream().map(index -> index.definition).toList());
        cloned.addAll(this);
        return AIsDeepCloneUtils.checkedClone(this, cloned);
    }

    /**
     * Clones elements with a common context, then rebuilds indexes from cloned
     * values. Key definitions are configuration and remain shared by identity.
     * @param aContext graph-clone context
     * @return detached graph-aware list preserving its index contracts
     */
    @SuppressWarnings("unchecked")
    @Override public AIcMultiMappedList<V> deepCloneWithContext(AIiDeepCloneContext aContext) {
        Object existing = AIsDeepCloneUtils.findClone(this, aContext);
        if (existing != null) return (AIcMultiMappedList<V>) existing;
        AIcMultiMappedList<V> cloned = new AIcMultiMappedList<>(minSize, maxSize,
                mutationPolicy, dynamicKeyDefs,
                indexes.stream().map(index -> index.definition).toList());
        AIsDeepCloneUtils.registerClone(this, cloned, aContext);
        List<V> clonedValues = new ArrayList<>(size());
        for (V value : this)
            clonedValues.add((V) AIsDeepCloneUtils.deepCloneValue(value, aContext));
        cloned.addAll(clonedValues);
        return cloned;
    }

    private void validateDefinition(AIiKeyDefinition<V, ?> definition) {
        Objects.requireNonNull(definition, "definition");
        String id = Objects.requireNonNull(definition.getId(), "definition id");
        if (id.isBlank() || byDefinition.containsKey(definition) || keyDefinition(id) != null)
            throw new IllegalArgumentException("Duplicate or blank key definition id: " + id);
    }

    private void registerDefinition(AIiKeyDefinition<V, ?> definition) {
        Index<V> index = new Index<>(definition);
        indexes.add(index);
        byDefinition.put(definition, index);
    }

    private void requireDynamic() {
        if (!dynamicKeyDefs) throw new IllegalStateException("Key definitions are fixed");
    }

    /** Returns the exact indexed definitions, in their declared order. */
    public List<AIiKeyDefinition<V, ?>> getKeyDefinitions() {
        var result = new ArrayList<AIiKeyDefinition<V, ?>>();
        for (Index<V> index : indexes) result.add(index.definition);
        return List.copyOf(result);
    }

    /** {@inheritDoc} */
    @Override public int getKeyCount() { return indexes.size(); }

    /** {@inheritDoc} */
    @Override public boolean isOneKeyList() { return indexes.size() == 1; }

    /** {@inheritDoc} */
    @Override public boolean isDynamicKeyDefsList() { return dynamicKeyDefs; }

    /** {@inheritDoc} */
    @Override public void addKeyDefinition(AIiKeyDefinition<V, ?> definition) {
        requireDynamic();
        validateDefinition(definition);
        // Do not mutate the registered definitions until the new index is valid.
        Index<V> candidate = new Index<>(definition);
        ensureIndexesCurrent();
        candidate.groups = buildIndex(candidate, entries);
        registerDefinition(definition);
        indexes.get(indexes.size() - 1).groups = candidate.groups;
        mutationVersion++;
    }

    /** {@inheritDoc} */
    @Override public boolean removeKeyDefinition(String id) {
        requireDynamic();
        Objects.requireNonNull(id, "id");
        for (int i = 0; i < indexes.size(); i++) {
            Index<V> index = indexes.get(i);
            if (index.definition.getId().equals(id)) {
                indexes.remove(i);
                byDefinition.remove(index.definition);
                mutationVersion++;
                return true;
            }
        }
        return false;
    }

    /** {@inheritDoc} */
    @Override public void clearKeyDefinitions() {
        requireDynamic();
        if (!indexes.isEmpty()) {
            indexes.clear();
            byDefinition.clear();
            mutationVersion++;
        }
    }

    /** {@inheritDoc} */
    @Override @SuppressWarnings("unchecked")
    public <K> Map<K, List<V>> getOneKeyMap() {
        if (!isOneKeyList()) throw new IllegalStateException("Exactly one key definition is required");
        return mapByKeyType((AIiKeyDefinition<V, K>) indexes.get(0).definition);
    }

    /** {@inheritDoc} */
    @Override @SuppressWarnings("unchecked")
    public <K> Map<K, List<V>> mapByKeyId(String id) {
        AIiKeyDefinition<V, ?> definition = keyDefinition(Objects.requireNonNull(id, "id"));
        if (definition == null) throw new IllegalArgumentException("Unregistered key definition: " + id);
        return mapByKeyType((AIiKeyDefinition<V, K>) definition);
    }

    /**
     * Constructs a list with the supplied definitions in declaration order.
     *
     * @param definitions non-null key definitions with unique non-blank identifiers
     * @throws NullPointerException if the array or one of its definitions is null
     * @throws IllegalArgumentException if a definition identifier is duplicated or blank
     */
    @SafeVarargs
    @SuppressWarnings("varargs")
    @Deprecated(since = "1.1", forRemoval = false)
    public AIcMultiMappedList(AIiKeyDefinition<V, ?>... definitions) {
        this(false, List.of(Objects.requireNonNull(definitions, "definitions")));
    }

    /** {@inheritDoc} */
    @Override public AIiKeyDefinition<V, ?> keyDefinition(String id) {
        Objects.requireNonNull(id, "id");
        for (Index<V> index : indexes)
            if (index.definition.getId().equals(id)) return index.definition;
        return null;
    }

    /** {@inheritDoc} */
    @Override public int size() { return entries.size(); }

    /** {@inheritDoc} */
    @Override public V get(int index) { return entries.get(index).value; }

    /** {@inheritDoc} */
    @Override public void add(int index, V value) {
        insertAll(index, List.of(Objects.requireNonNull(value, "value")));
    }

    /** {@inheritDoc} */
    @Override public boolean addAll(int index, Collection<? extends V> values) {
        Objects.requireNonNull(values, "values");
        List<V> copied = new ArrayList<>(values);
        if (index < 0 || index > size()) throw new IndexOutOfBoundsException(index);
        if (copied.isEmpty()) return false;
        insertAll(index, copied);
        return true;
    }

    /** {@inheritDoc} */
    @Override public boolean addAll(Collection<? extends V> values) { return addAll(size(), values); }

    private List<Entry<V>> insertAll(int index, Collection<? extends V> values) {
        List<Entry<V>> fresh = new ArrayList<>();
        for (V value : values) fresh.add(new Entry<>(value));
        List<Entry<V>> candidate = new ArrayList<>(entries);
        candidate.addAll(index, fresh);
        publish(candidate, Map.of(), true);
        return fresh;
    }

    /** {@inheritDoc} */
    @Override public V set(int index, V value) {
        Entry<V> old = entries.get(index);
        replaceEntry(old, value);
        return old.value;
    }

    private void replaceEntry(Entry<V> old, V value) {
        Entry<V> replacement = new Entry<>(value);
        List<Entry<V>> candidate = new ArrayList<>(entries);
        int index = position(old);
        candidate.set(index, replacement);
        IdentityHashMap<Entry<V>, Entry<V>> replaced = new IdentityHashMap<>();
        replaced.put(old, replacement);
        publish(candidate, replaced, false);
    }

    /** {@inheritDoc} */
    @Override public V remove(int index) {
        Entry<V> old = entries.get(index);
        removeEntry(old);
        return old.value;
    }

    private void removeEntry(Entry<V> old) {
        List<Entry<V>> candidate = new ArrayList<>(entries);
        candidate.remove(position(old));
        publish(candidate, Map.of(), true);
    }

    private int position(Entry<V> searched) {
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i) == searched) return i;
        }
        throw new IllegalStateException("Entry no longer belongs to the source list");
    }

    /** {@inheritDoc} */
    @Override protected void removeRange(int fromIndex, int toIndex) {
        List<Entry<V>> candidate = new ArrayList<>(entries);
        candidate.subList(fromIndex, toIndex).clear();
        if (fromIndex != toIndex) publish(candidate, Map.of(), true);
    }

    /** {@inheritDoc} */
    @Override public void clear() {
        if (!entries.isEmpty()) publish(List.of(), Map.of(), true);
    }

    /**
     * Removes all occurrences satisfying the predicate as one atomic mutation.
     *
     * @param predicate non-null condition evaluated against each stored value
     * @return true if any matching occurrences were removed
     * @throws NullPointerException if predicate is null
     * @throws RuntimeException if predicate throws; the list remains unchanged
     */
    @Override public boolean removeIf(Predicate<? super V> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        List<Entry<V>> candidate = new ArrayList<>();
        for (Entry<V> entry : entries) {
            if (!predicate.test(entry.value)) candidate.add(entry);
        }
        if (candidate.size() == entries.size()) return false;
        publish(candidate, Map.of(), true);
        return true;
    }

    /** {@inheritDoc} */
    @Override public boolean removeAll(Collection<?> values) {
        Objects.requireNonNull(values, "values");
        return removeIf(values::contains);
    }

    /** {@inheritDoc} */
    @Override public boolean retainAll(Collection<?> values) {
        Objects.requireNonNull(values, "values");
        return removeIf(value -> !values.contains(value));
    }

    /**
     * Replaces every occurrence as a single atomic operation, permitting keys to
     * be exchanged between different positions without intermediate collisions.
     *
     * @param operator non-null transformation applied once per old value
     * @throws NullPointerException if operator is null or produces a null value
     * @throws IllegalArgumentException if the result violates a unique key
     * @throws RuntimeException if a transformer or key extractor throws
     */
    @Override public void replaceAll(UnaryOperator<V> operator) {
        Objects.requireNonNull(operator, "operator");
        List<Entry<V>> candidate = new ArrayList<>();
        IdentityHashMap<Entry<V>, Entry<V>> replacements = new IdentityHashMap<>();
        for (Entry<V> old : entries) {
            Entry<V> updated = new Entry<>(operator.apply(old.value));
            candidate.add(updated);
            replacements.put(old, updated);
        }
        if (!candidate.isEmpty()) publish(candidate, replacements, false);
    }

    /**
     * Sorts all occurrences in place, preserving their identity and membership in
     * tracked sublists while changing their order in the parent list.
     *
     * @param comparator ordering comparator, or null for natural ordering
     * @throws ClassCastException if the selected comparison cannot order the values
     * @throws RuntimeException if comparator throws; the list remains unchanged
     */
    @Override public void sort(Comparator<? super V> comparator) {
        List<Entry<V>> candidate = new ArrayList<>(entries);
        candidate.sort((left, right) -> compareValues(left.value, right.value, comparator));
        if (!sameOrder(candidate, entries)) publish(candidate, Map.of(), true);
    }

    @SuppressWarnings("unchecked")
    private static <V> int compareValues(V left, V right, Comparator<? super V> comparator) {
        return comparator != null ? comparator.compare(left, right)
            : ((Comparable<? super V>) left).compareTo(right);
    }

    private static <V> boolean sameOrder(List<Entry<V>> a, List<Entry<V>> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (a.get(i) != b.get(i)) return false;
        return true;
    }

    private Map<Object, List<Entry<V>>> buildIndex(Index<V> index, List<Entry<V>> candidate) {
        Map<Object, List<Entry<V>>> groups = new HashMap<>();
        for (Entry<V> entry : candidate) {
            Object key = index.definition.extractKey(entry.value);
            if (key == null && index.definition.isRequired())
                throw new IllegalArgumentException("Missing required key from "
                        + index.definition.getId());
            List<Entry<V>> group = groups.computeIfAbsent(key, ignored -> new ArrayList<>());
            if (key != null && index.definition.isUnique() && !group.isEmpty())
                throw new IllegalArgumentException("Duplicate unique key for "
                        + index.definition.getId() + ": " + key);
            group.add(entry);
        }
        return groups;
    }

    private Map<Index<V>, Map<Object, List<Entry<V>>>> buildIndexes(List<Entry<V>> candidate) {
        Map<Index<V>, Map<Object, List<Entry<V>>>> result = new IdentityHashMap<>();
        for (Index<V> index : indexes) result.put(index, buildIndex(index, candidate));
        return result;
    }

    /** Prepares a full list replacement including every required/unique index. */
    public AIiPreparedChange prepareAtomicReplacement(List<? extends V> aValues) {
        Objects.requireNonNull(aValues, "values");
        List<Entry<V>> candidate = new ArrayList<>();
        Set<Entry<V>> used = Collections.newSetFromMap(new IdentityHashMap<>());
        for (V value : aValues) {
            Entry<V> matched = null;
            for (Entry<V> old : entries) {
                if (old.value == value && used.add(old)) { matched = old; break; }
            }
            candidate.add(matched == null ? new Entry<>(value) : matched);
        }
        return preparePublication(candidate, Map.of(), true);
    }

    private AIiPreparedChange preparePublication(List<Entry<V>> candidate,
            Map<Entry<V>, Entry<V>> replacements, boolean structural) {
        AIcChangeListenersManager.requireMutationAllowed();
        if (mutationPolicy == AInBoundsMutationPolicy.PREVENT_WORSENING &&
                (below(candidate.size()) > below(entries.size()) ||
                 above(candidate.size()) > above(entries.size())))
            throw new IllegalStateException("List mutation increases a cardinality constraint violation");
        Map<Index<V>, Map<Object, List<Entry<V>>>> next = buildIndexes(candidate);
        var before = new ArrayList<V>(entries.size());
        var after = new ArrayList<V>(candidate.size());
        for (Entry<V> entry : entries) before.add(entry.value);
        for (Entry<V> entry : candidate) after.add(entry.value);
        var event = new AIcdListChangeEvent<>(this, before, after);
        Set<Entry<V>> surviving = Collections.newSetFromMap(new IdentityHashMap<>());
        surviving.addAll(candidate);
        return AIiPreparedChange.guarded(new AIiPreparedChange() {
            @Override public void beforeChange() { changeListenersManager.beforeChange(event); }
            @Override public void commitWithoutValidation() {
                entries.clear();
                entries.addAll(candidate);
                for (Index<V> index : indexes) index.groups = next.get(index);
                mutationVersion++;
                indexesDirty = false;
                if (structural) modCount++;
                cleanSubLists();
                for (WeakReference<TrackedSubList> weak : subLists) {
                    TrackedSubList view = weak.get();
                    if (view != null) view.synchronizeMembers(surviving, replacements);
                }
            }
            @Override public void afterChange() { changeListenersManager.afterChange(event); }
        });
    }

    private void publish(List<Entry<V>> candidate, Map<Entry<V>, Entry<V>> replacements, boolean structural) {
        AIiPreparedChange change = preparePublication(candidate, replacements, structural);
        change.beforeChange();
        change.commitWithoutValidation();
        change.afterChange();
    }

    private long below(long aSize) { return minSize == null ? 0 : Math.max(0L, (long) minSize - aSize); }
    private long above(long aSize) { return maxSize == null ? 0 : Math.max(0L, aSize - maxSize); }

    /** {@inheritDoc} */
    @Override public Integer getMinSize() { return minSize; }
    /** {@inheritDoc} */
    @Override public Integer getMaxSize() { return maxSize; }
    /** {@inheritDoc} */
    @Override public AInBoundsMutationPolicy getMutationPolicy() { return mutationPolicy; }
    /** {@inheritDoc} */
    @Override public boolean isValid() { return below(size()) == 0 && above(size()) == 0; }
    /** {@inheritDoc} */
    @Override public List<AIcdBoundedListValidationIssue> getValidationIssues() {
        if (below(size()) > 0) return List.of(new AIcdBoundedListValidationIssue("MIN_ITEMS", size(), minSize));
        if (above(size()) > 0) return List.of(new AIcdBoundedListValidationIssue("MAX_ITEMS", size(), maxSize));
        return List.of();
    }

    /**
     * Applies a detached sequence of edits and reindexes the result as one transaction.
     * Existing entries are reused by reference where possible to retain live sublist membership.
     * @param aChange callback editing detached list values
     * @throws NullPointerException if callback is null
     * @throws IllegalStateException when resulting size worsens constraint violation
     */
    @Override public void modifyAtomically(java.util.function.Consumer<List<V>> aChange) {
        Objects.requireNonNull(aChange, "Change callback");
        List<V> changed = new ArrayList<>();
        for (Entry<V> item : entries) changed.add(item.value);
        aChange.accept(changed);
        List<Entry<V>> candidate = new ArrayList<>();
        Set<Entry<V>> used = Collections.newSetFromMap(new IdentityHashMap<>());
        for (V item : changed) {
            Entry<V> found = null;
            for (Entry<V> old : entries) {
                if (old.value == item && used.add(old)) { found = old; break; }
            }
            candidate.add(found != null ? found : new Entry<>(item));
        }
        if (!sameOrder(candidate, entries)) publish(candidate, Map.of(), true);
    }

    /** {@inheritDoc} */
    @Override public String getInvalidStateMessage(java.util.Locale aLocale) {
        return AIiMultiMappedList.super.getInvalidStateMessage(aLocale);
    }

    private void cleanSubLists() {
        Reference<? extends TrackedSubList> ref;
        while ((ref = subListQueue.poll()) != null) subLists.remove(ref);
    }

    private TrackedSubList track(List<Entry<V>> membership, int insertionHint) {
        cleanSubLists();
        TrackedSubList view = new TrackedSubList(membership, insertionHint);
        subLists.add(new WeakReference<>(view, subListQueue));
        return view;
    }

    /**
     * Returns a backed membership view of the specified current positional range.
     * Subsequent parent insertions do not become sublist members; deletions from
     * any view remove the same occurrences from every active sublist. Insertion
     * through the returned view also inserts into the parent and into this view.
     *
     * @param fromIndex inclusive index in the current list
     * @param toIndex exclusive index in the current list
     * @return independently tracked, live membership sublist, weakly registered
     * @throws IndexOutOfBoundsException if a bound is outside the list or
     *                                   fromIndex exceeds toIndex
     */
    @Override public List<V> subList(int fromIndex, int toIndex) {
        Objects.checkFromToIndex(fromIndex, toIndex, entries.size());
        return track(new ArrayList<>(entries.subList(fromIndex, toIndex)), fromIndex);
    }

    /** {@inheritDoc} */
    @Override public AIiMultiMappedList<V> copyRange(int fromIndex, int toIndex) {
        Objects.checkFromToIndex(fromIndex, toIndex, entries.size());
        List<AIiKeyDefinition<V, ?>> definitions = new ArrayList<>();
        for (Index<V> index : indexes) definitions.add(index.definition);
        AIcMultiMappedList<V> copied = new AIcMultiMappedList<>(minSize, maxSize, mutationPolicy, dynamicKeyDefs, definitions);
        copied.addAll(new ArrayList<>(this.subList(fromIndex, toIndex)));
        return copied;
    }

    /** {@inheritDoc} */
    @SuppressWarnings("unchecked")
    @Override public <K> Map<K, List<V>> mapByKeyType(AIiKeyDefinition<V, K> definition) {
        Objects.requireNonNull(definition, "definition");
        Index<V> index = byDefinition.get(definition);
        if (index == null) throw new IllegalArgumentException("Unregistered key definition: " + definition.getId());
        if (index.view == null) index.view = new MapView<>(index);
        return (Map<K, List<V>>) index.view;
    }

    private List<V> snapshot(Collection<Entry<V>> group) {
        List<V> result = new ArrayList<>(group.size());
        for (Entry<V> entry : group) result.add(entry.value);
        return Collections.unmodifiableList(result);
    }

    private List<V> removeGroup(Index<V> index, Object key) {
        ensureIndexesCurrent();
        List<Entry<V>> matching = index.groups.get(key);
        if (matching == null) return null;
        List<V> result = snapshot(matching);
        Set<Entry<V>> removed = Collections.newSetFromMap(new IdentityHashMap<>());
        removed.addAll(matching);
        List<Entry<V>> candidate = new ArrayList<>();
        for (Entry<V> entry : entries) if (!removed.contains(entry)) candidate.add(entry);
        publish(candidate, Map.of(), true);
        return result;
    }

    private final class MapView<K> extends AbstractMap<K, List<V>> {
        private final Index<V> index;
        private final Set<Map.Entry<K, List<V>>> entrySet = new MapEntries();

        private MapView(Index<V> index) { this.index = index; }
        private void ensureRegistered() {
            if (byDefinition.get(index.definition) != index)
                throw new IllegalStateException("This key definition is no longer registered");
            ensureIndexesCurrent();
        }
        /** {@inheritDoc} */
        @Override public int size() { ensureRegistered(); return index.groups.size(); }
        /** {@inheritDoc} */
        @Override public boolean containsKey(Object key) { ensureRegistered(); return index.groups.containsKey(key); }
        /** {@inheritDoc} */
        @Override public List<V> get(Object key) {
            ensureRegistered();
            List<AIcMultiMappedList.Entry<V>> group = index.groups.get(key);
            return group == null ? null : snapshot(group);
        }
        /** {@inheritDoc} */
        @Override public List<V> put(K key, List<V> values) {
            throw new UnsupportedOperationException("Insert values through the parent list");
        }
        /** {@inheritDoc} */
        @Override public List<V> remove(Object key) { ensureRegistered(); return removeGroup(index, key); }
        /** {@inheritDoc} */
        @Override public void clear() { ensureRegistered(); AIcMultiMappedList.this.clear(); }
        /** {@inheritDoc} */
        @Override public Set<Map.Entry<K, List<V>>> entrySet() { ensureRegistered(); return entrySet; }

        private final class MapEntries extends AbstractSet<Map.Entry<K, List<V>>> {
            /** {@inheritDoc} */
            @Override public int size() { ensureRegistered(); return index.groups.size(); }
            /** {@inheritDoc} */
            @Override public void clear() { MapView.this.clear(); }
            /** {@inheritDoc} */
            @Override public Iterator<Map.Entry<K, List<V>>> iterator() {
                List<Object> keys = new ArrayList<>(index.groups.keySet());
                return new Iterator<>() {
                    private int cursor;
                    private Object last;
                    private boolean removable;
                    private long expectedVersion = mutationVersion;

                    private void check() {
                        if (expectedVersion != mutationVersion) {
                            throw new java.util.ConcurrentModificationException();
                        }
                    }
                    /** {@inheritDoc} */
                    @Override public boolean hasNext() { check(); return cursor < keys.size(); }
                    /** {@inheritDoc} */
                    @SuppressWarnings("unchecked")
                    @Override public Map.Entry<K, List<V>> next() {
                        check();
                        if (!hasNext()) throw new java.util.NoSuchElementException();
                        Object key = keys.get(cursor++);
                        last = key;
                        removable = true;
                        return new SimpleImmutableEntry<>((K) key, MapView.this.get(key));
                    }
                    /** {@inheritDoc} */
                    @Override public void remove() {
                        check();
                        if (!removable) throw new IllegalStateException("next() not called");
                        MapView.this.remove(last);
                        expectedVersion = mutationVersion;
                        removable = false;
                    }
                };
            }
        }
    }

    private final class TrackedSubList extends AbstractList<V> {
        private final List<Entry<V>> members;
        private int insertionHint;

        private TrackedSubList(List<Entry<V>> members, int insertionHint) {
            this.members = members;
            this.insertionHint = insertionHint;
        }

        private void synchronizeMembers(Set<Entry<V>> surviving, Map<Entry<V>, Entry<V>> replacements) {
            boolean changed = false;
            for (int i = members.size() - 1; i >= 0; i--) {
                Entry<V> old = members.get(i);
                Entry<V> replacement = replacements.get(old);
                if (replacement != null) {
                    members.set(i, replacement);
                } else if (!surviving.contains(old)) {
                    members.remove(i);
                    changed = true;
                }
            }
            if (changed) modCount++;
        }

        /** {@inheritDoc} */
        @Override public int size() { return members.size(); }
        /** {@inheritDoc} */
        @Override public V get(int index) { return members.get(index).value; }
        /** {@inheritDoc} */
        @Override public V set(int index, V value) {
            Entry<V> old = members.get(index);
            replaceEntry(old, value);
            return old.value;
        }
        /** {@inheritDoc} */
        @Override public void add(int index, V value) {
            addAll(index, List.of(Objects.requireNonNull(value, "value")));
        }
        /** {@inheritDoc} */
        @Override public boolean addAll(int index, Collection<? extends V> values) {
            Objects.requireNonNull(values, "values");
            if (index < 0 || index > members.size()) throw new IndexOutOfBoundsException(index);
            List<V> copied = new ArrayList<>(values);
            if (copied.isEmpty()) return false;
            int sourcePosition = insertionPosition(index);
            List<Entry<V>> fresh = insertAll(sourcePosition, copied);
            members.addAll(index, fresh);
            modCount++;
            return true;
        }
        private int insertionPosition(int index) {
            if (index < members.size()) return position(members.get(index));
            if (!members.isEmpty()) return position(members.get(members.size() - 1)) + 1;
            return Math.min(insertionHint, entries.size());
        }
        /** {@inheritDoc} */
        @Override public V remove(int index) {
            Entry<V> old = members.get(index);
            removeEntry(old);
            return old.value;
        }
        /** {@inheritDoc} */
        @Override protected void removeRange(int fromIndex, int toIndex) {
            Objects.checkFromToIndex(fromIndex, toIndex, members.size());
            if (fromIndex == toIndex) return;
            Set<Entry<V>> removed = Collections.newSetFromMap(new IdentityHashMap<>());
            removed.addAll(members.subList(fromIndex, toIndex));
            List<Entry<V>> candidate = new ArrayList<>();
            for (Entry<V> entry : entries) if (!removed.contains(entry)) candidate.add(entry);
            publish(candidate, Map.of(), true);
        }
        /** {@inheritDoc} */
        @Override public List<V> subList(int fromIndex, int toIndex) {
            Objects.checkFromToIndex(fromIndex, toIndex, members.size());
            return track(new ArrayList<>(members.subList(fromIndex, toIndex)), insertionPosition(fromIndex));
        }
        /** {@inheritDoc} */
        @Override public boolean removeIf(Predicate<? super V> predicate) {
            Objects.requireNonNull(predicate, "predicate");
            Set<Entry<V>> removed = Collections.newSetFromMap(new IdentityHashMap<>());
            for (Entry<V> entry : members) if (predicate.test(entry.value)) removed.add(entry);
            if (removed.isEmpty()) return false;
            List<Entry<V>> candidate = new ArrayList<>();
            for (Entry<V> entry : entries) if (!removed.contains(entry)) candidate.add(entry);
            publish(candidate, Map.of(), true);
            return true;
        }
        /** {@inheritDoc} */
        @Override public boolean removeAll(Collection<?> values) {
            Objects.requireNonNull(values, "values");
            return removeIf(values::contains);
        }
        /** {@inheritDoc} */
        @Override public boolean retainAll(Collection<?> values) {
            Objects.requireNonNull(values, "values");
            return removeIf(value -> !values.contains(value));
        }
        /** {@inheritDoc} */
        @Override public void replaceAll(UnaryOperator<V> operator) {
            Objects.requireNonNull(operator, "operator");
            IdentityHashMap<Entry<V>, Entry<V>> changes = new IdentityHashMap<>();
            for (Entry<V> old : members) changes.put(old, new Entry<>(operator.apply(old.value)));
            List<Entry<V>> candidate = new ArrayList<>(entries);
            for (int i = 0; i < candidate.size(); i++) {
                Entry<V> replacement = changes.get(candidate.get(i));
                if (replacement != null) candidate.set(i, replacement);
            }
            if (!changes.isEmpty()) publish(candidate, changes, false);
        }
        /** {@inheritDoc} */
        @Override public void sort(Comparator<? super V> comparator) {
            List<Entry<V>> sorted = new ArrayList<>(members);
            sorted.sort((a, b) -> compareValues(a.value, b.value, comparator));
            if (sameOrder(sorted, members)) return;
            List<Entry<V>> candidate = new ArrayList<>(entries);
            Set<Entry<V>> selected = Collections.newSetFromMap(new IdentityHashMap<>());
            selected.addAll(members);
            int next = 0;
            for (int i = 0; i < candidate.size(); i++) {
                if (selected.contains(candidate.get(i))) candidate.set(i, sorted.get(next++));
            }
            publish(candidate, Map.of(), true);
            members.clear();
            members.addAll(sorted);
            modCount++;
        }
    }
}
