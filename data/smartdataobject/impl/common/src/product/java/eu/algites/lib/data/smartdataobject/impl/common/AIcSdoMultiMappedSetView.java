package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIiKeyDefinition;
import eu.algites.lib.common.set.*;
import java.util.*;
import java.util.function.*;

final class AIcSdoMultiMappedSetView<T> extends AIcSdoSetView<T> implements AIiMultiMappedSet<T> {
    private Map<?,List<T>> singleMap;
    private final IdentityHashMap<AIiKeyDefinition<T,?>,Map<?,List<T>>> maps = new IdentityHashMap<>();
    AIcSdoMultiMappedSetView(Supplier<AIiBoundedSet<T>> aSource, Supplier<AIiBoundedSet<T>> aFactory,
                             Consumer<AIiBoundedSet<T>> aAttach, Supplier<Boolean> aPresent,
                             boolean aReadOnly, Function<T,T> aProject) {
        super(aSource,aFactory,aAttach,aPresent,aReadOnly,aProject);
    }
    private AIiMultiMappedSet<T> mapped() { return (AIiMultiMappedSet<T>) current(); }
    @Override public AIiKeyDefinition<T,?> keyDefinition(String aId) { return mapped().keyDefinition(aId); }
    @Override public int getKeyCount() { return mapped().getKeyCount(); }
    @Override public boolean isDynamicKeyDefsSet() { return !isReadOnly() && mapped().isDynamicKeyDefsSet(); }
    @Override public void addKeyDefinition(AIiKeyDefinition<T,?> aDefinition) {
        mutate(aSet -> { ((AIiMultiMappedSet<T>) aSet).addKeyDefinition(aDefinition); return null; }, true);
    }
    @Override public boolean removeKeyDefinition(String aId) {
        return mutate(aSet -> ((AIiMultiMappedSet<T>) aSet).removeKeyDefinition(aId), false);
    }
    @Override public void clearKeyDefinitions() {
        mutate(aSet -> { ((AIiMultiMappedSet<T>) aSet).clearKeyDefinitions(); return null; }, false);
    }
    @SuppressWarnings("unchecked")
    @Override public <K> Map<K,List<T>> getOneKeyMap() {
        if (getKeyCount() != 1) throw new IllegalStateException("Expected exactly one key");
        // Resolve the actual map on every access, preserving field binding.
        if (singleMap == null) singleMap = this.<K>view(() -> mapped().<K>getOneKeyMap());
        return (Map<K,List<T>>) (Map<?,?>) singleMap;
    }
    @SuppressWarnings("unchecked")
    @Override public <K> Map<K,List<T>> mapByKeyType(AIiKeyDefinition<T,K> aDefinition) {
        mapped().mapByKeyType(aDefinition);
        return (Map<K,List<T>>) (Map<?,?>) maps.computeIfAbsent(aDefinition,
                aKey -> view(() -> mapped().mapByKeyType(aDefinition)));
    }
    private <K> Map<K,List<T>> view(Supplier<Map<K,List<T>>> aSource) {
        Map<K,List<T>> locView = new AbstractMap<>() {
            @Override public List<T> get(Object aKey) {
                var locValues = aSource.get().get(aKey);
                return locValues == null ? null : locValues.stream().map(AIcSdoMultiMappedSetView.this::project).toList();
            }
            @Override public List<T> remove(Object aKey) {
                requireWritable(); return aSource.get().remove(aKey);
            }
            @Override public void clear() { requireWritable(); aSource.get().clear(); }
            @Override public Set<Entry<K,List<T>>> entrySet() {
                return new AbstractSet<>() {
                    public int size() { return aSource.get().size(); }
                    public Iterator<Entry<K,List<T>>> iterator() {
                        var locKeys = new ArrayList<>(aSource.get().keySet()).iterator();
                        return new Iterator<>() {
                            private K key;
                            private boolean removable;
                            public boolean hasNext() { return locKeys.hasNext(); }
                            public Entry<K,List<T>> next() {
                                key = locKeys.next(); removable = true;
                                return new SimpleImmutableEntry<>(key, locViewValue(key));
                            }
                            public void remove() {
                                requireWritable();
                                if (!removable) throw new IllegalStateException();
                                aSource.get().remove(key); removable = false;
                            }
                        };
                    }
                    private List<T> locViewValue(K aKey) {
                        return aSource.get().get(aKey).stream().map(AIcSdoMultiMappedSetView.this::project).toList();
                    }
                };
            }
        };
        return isReadOnly() ? Collections.unmodifiableMap(locView) : locView;
    }
}
