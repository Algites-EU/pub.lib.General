package eu.algites.lib.common.set;

import eu.algites.lib.common.list.*;
import eu.algites.lib.common.object.cloning.AIiDeepCloneContext;
import java.util.*;

/** Set facade over the existing transactional multi-mapped list. */
public class AIcMultiMappedSet<V> extends AIcBoundedSet<V> implements AIiMultiMappedSet<V> {
    public AIcMultiMappedSet() { super(new AIcMultiMappedList<>()); }
    public AIcMultiMappedSet(Integer aMin, Integer aMax) { super(new AIcMultiMappedList<>(aMin, aMax)); }
    public AIcMultiMappedSet(boolean aDynamic, Collection<? extends AIiKeyDefinition<V, ?>> aDefinitions) {
        super(new AIcMultiMappedList<>(aDynamic, aDefinitions));
    }
    @SafeVarargs
    public AIcMultiMappedSet(boolean aDynamic, AIiKeyDefinition<V, ?>... aDefinitions) {
        super(new AIcMultiMappedList<>(aDynamic, aDefinitions));
    }
    public AIcMultiMappedSet(Integer aMin, Integer aMax, AInBoundsMutationPolicy aPolicy,
            boolean aDynamic, Collection<? extends AIiKeyDefinition<V, ?>> aDefinitions) {
        super(new AIcMultiMappedList<>(aMin, aMax, aPolicy, aDynamic, aDefinitions));
    }
    private AIcMultiMappedList<V> mapped() { return (AIcMultiMappedList<V>) delegate(); }
    @Override public <K> Map<K, List<V>> mapByKeyType(AIiKeyDefinition<V, K> aDefinition) { return mapped().mapByKeyType(aDefinition); }
    @Override public AIiKeyDefinition<V, ?> keyDefinition(String aId) { return mapped().keyDefinition(aId); }
    @Override public int getKeyCount() { return mapped().getKeyCount(); }
    @Override public boolean isDynamicKeyDefsSet() { return mapped().isDynamicKeyDefsList(); }
    @Override public <K> Map<K, List<V>> getOneKeyMap() { return mapped().getOneKeyMap(); }
    @Override public void addKeyDefinition(AIiKeyDefinition<V, ?> aDefinition) { mapped().addKeyDefinition(aDefinition); }
    @Override public boolean removeKeyDefinition(String aId) { return mapped().removeKeyDefinition(aId); }
    @Override public void clearKeyDefinitions() { mapped().clearKeyDefinitions(); }
    public List<AIiKeyDefinition<V, ?>> getKeyDefinitions() { return mapped().getKeyDefinitions(); }
    public void invalidateIndexes() { mapped().invalidateIndexes(); }
    @Override public AIcMultiMappedSet<V> clone() { return (AIcMultiMappedSet<V>) super.clone(); }
    @Override public AIcMultiMappedSet<V> deepCloneWithContext(AIiDeepCloneContext aContext) {
        return (AIcMultiMappedSet<V>) super.deepCloneWithContext(aContext);
    }
}
