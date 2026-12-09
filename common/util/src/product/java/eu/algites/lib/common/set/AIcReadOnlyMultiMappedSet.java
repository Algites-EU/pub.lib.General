package eu.algites.lib.common.set;

import eu.algites.lib.common.list.AIiKeyDefinition;
import java.util.*;
import java.util.function.Function;

/** Read-only view preserving the indexed collection contract. */
public class AIcReadOnlyMultiMappedSet<T> extends AIcReadOnlyBoundedSet<T> implements AIiMultiMappedSet<T> {
    private final AIiMultiMappedSet<T> mapped;
    private final Map<Map<?,List<T>>,Map<?,List<T>>> singleMaps = new IdentityHashMap<>();
    private final Map<AIiKeyDefinition<T, ?>, Map<?, List<T>>> maps = new IdentityHashMap<>();
    public AIcReadOnlyMultiMappedSet(AIiMultiMappedSet<T> aSource) { this(aSource, Function.identity()); }
    public AIcReadOnlyMultiMappedSet(AIiMultiMappedSet<T> aSource, Function<T,T> aProject) {
        super(aSource, aProject); mapped = aSource;
    }
    @Override public AIiKeyDefinition<T, ?> keyDefinition(String aId) { return mapped.keyDefinition(aId); }
    @Override public int getKeyCount() { return mapped.getKeyCount(); }
    @Override public void addKeyDefinition(AIiKeyDefinition<T, ?> aDefinition) { throw new UnsupportedOperationException(); }
    @Override public boolean removeKeyDefinition(String aId) { throw new UnsupportedOperationException(); }
    @Override public void clearKeyDefinitions() { throw new UnsupportedOperationException(); }
    @Override @SuppressWarnings("unchecked") public <K> Map<K, List<T>> getOneKeyMap() {
        if (!isOneKeySet()) throw new IllegalStateException("Expected one key");
        Map<K,List<T>> locMap = mapped.getOneKeyMap();
        return (Map<K,List<T>>) (Map<?,?>) singleMaps.computeIfAbsent(locMap, aKey -> view(locMap));
    }
    @SuppressWarnings("unchecked")
    @Override public <K> Map<K, List<T>> mapByKeyType(AIiKeyDefinition<T,K> aDefinition) {
        Map<K,List<T>> locMap = mapped.mapByKeyType(aDefinition);
        return (Map<K,List<T>>) (Map<?,?>) maps.computeIfAbsent(aDefinition, aKey -> view(locMap));
    }
    private <K> Map<K,List<T>> view(Map<K,List<T>> aMap) {
        return Collections.unmodifiableMap(new AbstractMap<K,List<T>>() {
            @Override public List<T> get(Object aKey) {
                List<T> locItems = aMap.get(aKey);
                return locItems == null ? null : locItems.stream().map(project).toList();
            }
            @Override public Set<Entry<K,List<T>>> entrySet() {
                Set<Entry<K,List<T>>> locEntries = new LinkedHashSet<>();
                aMap.forEach((aKey,aItems) -> locEntries.add(new SimpleImmutableEntry<>(aKey, aItems.stream().map(project).toList())));
                return Collections.unmodifiableSet(locEntries);
            }
        });
    }
}
