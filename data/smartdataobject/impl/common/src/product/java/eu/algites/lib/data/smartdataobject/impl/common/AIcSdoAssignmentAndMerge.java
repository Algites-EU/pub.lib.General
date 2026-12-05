package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIcMultiMappedList;
import eu.algites.lib.common.list.AIiKeyDefinition;
import eu.algites.lib.common.object.change.AIiPreparedChange;
import eu.algites.lib.common.object.change.AIxChangeNotificationException;
import eu.algites.lib.common.object.change.AIxChangeRejectedException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeConflictException;
import eu.algites.lib.data.smartdataobject.AIxSdoIncompatibleSourceException;
import eu.algites.lib.data.smartdataobject.AIiSdoMergePolicy;
import eu.algites.lib.data.smartdataobject.AIiSdoValueSource;
import eu.algites.lib.data.smartdataobject.AIiSmartDataObject;
import eu.algites.lib.data.smartdataobject.AInSdoFieldValueLoadingMode;
import eu.algites.lib.data.smartdataobject.AInSdoMergeListStrategy;
import eu.algites.lib.data.smartdataobject.AInSdoMergeMatchedItemStrategy;
import eu.algites.lib.data.smartdataobject.AInSdoMergeObjectStrategy;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Internal raw-state assignment and graph-aware SDO merge; never evaluates defaults. */
final class AIcSdoAssignmentAndMerge {
    private AIcSdoAssignmentAndMerge() { }

    private static AIcSmartDataObject<?, ?> backing(AIiSdoValueSource source) {
        Objects.requireNonNull(source, "source");
        if (source instanceof AIcSmartDataObject<?, ?> sdo) return sdo;
        if (source instanceof AIcSmartDataObjectProxy<?> proxy) return proxy.sdoBackingObject();
        throw new AIxSdoIncompatibleSourceException("Source does not expose supported SDO raw-state metadata: "
                + source.getClass().getName());
    }

    static AIcSmartDataObject<?, ?> cloneSource(AIiSdoValueSource source) {
        return backing(source).deepClone();
    }

    private static Map<String, Object> sourceFields(AIiSdoValueSource source) {
        // Preserve the internal EMPTY state; getRawValues() and _toMapping() normalize it.
        return new LinkedHashMap<>(backing(source).rawGraphFields());
    }

    /** Reject missing field declarations and incompatible types before any writes. */
    private static void compatible(AIcSmartDataObject<?, ?> target,
                                   AIcSmartDataObject<?, ?> source,
                                   Map<String, Object> values) {
        var targetBinding = target.getClass().getAnnotation(AIaSmartDataObjectImplementationBinding.class);
        var sourceBinding = source.getClass().getAnnotation(AIaSmartDataObjectImplementationBinding.class);
        if (targetBinding != null && sourceBinding != null) {
            boolean commonContract = false;
            for (Class<?> targetContract : targetBinding.readContracts())
                for (Class<?> sourceContract : sourceBinding.readContracts())
                    if (targetContract.isAssignableFrom(sourceContract) ||
                            sourceContract.isAssignableFrom(targetContract)) commonContract = true;
            if (!commonContract)
                throw new AIxSdoIncompatibleSourceException("Incompatible SDO read contracts: "
                        + target.getClass().getName() + " / " + source.getClass().getName());
        } else if (target.getClass() != source.getClass()) {
            throw new AIxSdoIncompatibleSourceException("Different SDO types without common read-contract bindings");
        }
        var targetMetadata = AIsSmartDataObjectMetadataRegistry.forType(target.getClass());
        var sourceMetadata = AIsSmartDataObjectMetadataRegistry.forType(source.getClass());
        for (String name : values.keySet()) {
            var from = sourceMetadata.getField(name);
            var to = targetMetadata.getField(name);
            if (from == null || to == null ||
                    !to.getDataFieldName().equals(from.getDataFieldName()))
                throw new AIxSdoIncompatibleSourceException("Incompatible SDO field: " + name);
            Class<?> sourceType = from.getEffectiveGetter().getReturnType();
            Class<?> targetType = to.getEffectiveGetter().getReturnType();
            if (!targetType.isAssignableFrom(sourceType) && !sourceType.isAssignableFrom(targetType))
                throw new AIxSdoIncompatibleSourceException("Incompatible SDO field type: " + name);
        }
    }

    /** Execute the complete change plan in four bounded phases, without rollback.
     * Failed preflight leaves every target node and list unchanged. Commit may still
     * fail on VM errors or unexpected collection implementations: not ACID. */
    private static void execute(List<AIiPreparedChange> changes,
            IdentityHashMap<Object, Map<String, Object>> projected) {
        try (var scope = AIcSdoChangePlanContext.activate(projected)) {
            for (AIiPreparedChange change : changes) change.beforeChange();
        }
        int attempted = 0;
        Throwable commitFailure = null;
        for (AIiPreparedChange change : changes) {
            attempted++; // A partially executed commit still needs its afterChange notifications.
            try { change.commitWithoutValidation(); }
            catch (RuntimeException | Error failure) {
                commitFailure = failure;
                break;
            }
        }
        AIxChangeNotificationException notificationFailure = null;
        for (int i = 0; i < attempted; i++) {
            try { changes.get(i).afterChange(); }
            catch (RuntimeException error) {
                if (notificationFailure == null) notificationFailure = new AIxChangeNotificationException(
                        "A post-commit listener failed; the target was already modified", error);
                else notificationFailure.addSuppressed(error);
            }
        }
        if (commitFailure != null) {
            if (notificationFailure != null) commitFailure.addSuppressed(notificationFailure);
            if (commitFailure instanceof Error serious) throw serious;
            throw (RuntimeException) commitFailure;
        }
        if (notificationFailure != null) throw notificationFailure;
    }

    static void assign(AIcSmartDataObject<?, ?> target, AIiSdoValueSource source) {
        AIcSmartDataObject<?, ?> src = backing(source);
        Map<String, Object> values = sourceFields(src);
        compatible(target, src, values);
        if (target == src) return;
        List<AIiPreparedChange> changes = new ArrayList<>();
        IdentityHashMap<Object, Map<String, Object>> projected = new IdentityHashMap<>();
        projected.put(target, values);
        for (var entry : values.entrySet()) {
            try { changes.add(target.prepareRawAssignment(entry.getKey(), entry.getValue())); }
            catch (AIxChangeRejectedException error) { throw error; }
            catch (RuntimeException error) {
                throw new AIxChangeRejectedException(
                        "SDO assignment rejected at " + entry.getKey() + ": " + error.getMessage(), error);
            }
        }
        execute(changes, projected);
    }

    static void merge(AIcSmartDataObject<?, ?> target, AIiSdoValueSource source, AIiSdoMergePolicy policy) {
        AIcSmartDataObject<?, ?> src = backing(source);
        Objects.requireNonNull(policy, "policy");
        Operation operation = new Operation(policy);
        operation.mergeNode(target, src, "");
        execute(operation.changes, operation.projected);
    }

    private static final class Operation {
        private final AIiSdoMergePolicy policy;
        private final List<AIiPreparedChange> changes = new ArrayList<>();
        private final IdentityHashMap<Object, Map<String, Object>> projected = new IdentityHashMap<>();
        private final IdentityHashMap<Object, IdentityHashMap<Object, Boolean>> visited =
                new IdentityHashMap<>();
        Operation(AIiSdoMergePolicy aPolicy) { policy = aPolicy; }

        private void stageField(AIcSmartDataObject<?, ?> target, String name, Object incoming, String path) {
            try {
                changes.add(target.prepareRawAssignment(name, incoming));
                projected.computeIfAbsent(target, ignored -> new LinkedHashMap<>()).put(name, incoming);
            }
            catch (AIxChangeRejectedException error) { throw error; }
            catch (RuntimeException error) { throw new AIxSdoMergeConflictException(path, error.getMessage(), error); }
        }

        private boolean mark(Object target, Object source) {
            IdentityHashMap<Object, Boolean> sources = visited.computeIfAbsent(target, key -> new IdentityHashMap<>());
            return sources.put(source, true) == null;
        }

        void mergeNode(AIcSmartDataObject<?, ?> target, AIcSmartDataObject<?, ?> source,
                       String prefix) {
            if (target == source || !mark(target, source)) return;
            Map<String, Object> raw = sourceFields(source);
            compatible(target, source, raw);
            Map<String, Object> targetRaw = target.rawGraphFields();
            for (var entry : raw.entrySet()) {
                String name = entry.getKey();
                String path = prefix.isEmpty() ? name : prefix + "." + name;
                Object incoming = entry.getValue();
                Object existing = targetRaw.get(name);
                if (!targetRaw.containsKey(name) || incoming == null ||
                        AIcSmartDataObject.isRawEmptySentinel(incoming)) {
                    stageField(target, name, incoming, path);
                } else if (existing instanceof AIcSmartDataObject<?, ?> previous &&
                        incoming instanceof AIcSmartDataObject<?, ?> next &&
                        policy.objectStrategy(path) == AInSdoMergeObjectStrategy.RECURSIVE) {
                    mergeNode(previous, next, path);
                } else if (existing instanceof AIcMultiMappedList<?> mapped && incoming instanceof List<?> sourceList) {
                    if (policy.listStrategy(path, true) == AInSdoMergeListStrategy.REPLACE)
                        stageField(target, name, incoming, path);
                    else mergeList(mapped, sourceList, path, true);
                } else if (existing instanceof AIcBoundedList<?> bounded && incoming instanceof List<?> sourceList) {
                    if (policy.listStrategy(path, false) == AInSdoMergeListStrategy.REPLACE)
                        stageField(target, name, incoming, path);
                    else mergeList(bounded, sourceList, path, false);
                } else {
                    stageField(target, name, incoming, path);
                }
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private void mergeList(List<?> target, List<?> source, String path, boolean mapped) {
            if (target == source || !mark(target, source)) return;
            AInSdoMergeListStrategy mode = Objects.requireNonNull(policy.listStrategy(path, mapped));
            if (mode == AInSdoMergeListStrategy.REPLACE)
                throw new IllegalArgumentException("REPLACE must be handled at the SDO field level: " + path);
            if (mapped) {
                AIcMultiMappedList list = (AIcMultiMappedList) target;
                AIiKeyDefinition key = mode == AInSdoMergeListStrategy.MERGE_BY_KEY
                        ? chooseKey(list, path) : null;
                try {
                    List work = new ArrayList(list);
                    update(work, source, mode, key, path);
                    changes.add(list.prepareAtomicReplacement(work));
                } catch (AIxChangeRejectedException rejected) { throw rejected; }
                  catch (RuntimeException failure) {
                    throw new AIxSdoMergeConflictException(path, failure.getMessage(), failure);
                }
            } else {
                if (mode == AInSdoMergeListStrategy.MERGE_BY_KEY)
                    throw new AIxSdoMergeConflictException(path,
                            "MERGE_BY_KEY requires a MultiMappedList", null);
                try {
                    AIcBoundedList list = (AIcBoundedList) target;
                    List work = new ArrayList(list);
                    update(work, source, mode, null, path);
                    changes.add(list.prepareAtomicReplacement(work));
                } catch (AIxChangeRejectedException rejected) { throw rejected; }
                  catch (RuntimeException failure) {
                    throw new AIxSdoMergeConflictException(path, failure.getMessage(), failure);
                }
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private AIiKeyDefinition chooseKey(AIcMultiMappedList<?> list, String path) {
            String requested = policy.mergeKeyId(path);
            List<AIiKeyDefinition> candidates = new ArrayList<>();
            for (Object value : list.getKeyDefinitions()) {
                AIiKeyDefinition definition = (AIiKeyDefinition) value;
                if (definition.isUnique() && definition.isRequired()) {
                    if (requested == null || requested.equals(definition.getId())) candidates.add(definition);
                }
            }
            if (candidates.size() != 1)
                throw new AIxSdoMergeConflictException(path,
                        "Ambiguous or missing required unique merge key; select mergeKeyId or another list strategy", null);
            return candidates.get(0);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private void update(List work, List<?> source, AInSdoMergeListStrategy mode,
                            AIiKeyDefinition key, String path) {
            for (Object incoming : new ArrayList<>(source)) {
                if (mode == AInSdoMergeListStrategy.APPEND) { work.add(incoming); continue; }
                if (mode == AInSdoMergeListStrategy.APPEND_DISTINCT) {
                    if (!work.contains(incoming)) work.add(incoming);
                    continue;
                }
                Object incomingKey = key.extractKey(incoming);
                if (incomingKey == null)
                    throw new IllegalArgumentException("Required merge key missing for " + path);
                int matched = -1;
                for (int i = 0; i < work.size(); i++) {
                    if (Objects.equals(incomingKey, key.extractKey(work.get(i)))) {
                        if (matched >= 0) throw new IllegalArgumentException("Ambiguous merge key: " + incomingKey);
                        matched = i;
                    }
                }
                if (matched < 0) { work.add(incoming); continue; }
                Object current = work.get(matched);
                if (current == incoming) continue;
                if (policy.matchedItemStrategy(path) == AInSdoMergeMatchedItemStrategy.RECURSIVE &&
                        current instanceof AIcSmartDataObject<?, ?> oldSdo &&
                        incoming instanceof AIcSmartDataObject<?, ?> newSdo) {
                    // Detached clone protects all live index states until the complete list validates.
                    AIcSmartDataObject<?, ?> staged = oldSdo.deepClone();
                    Operation detached = new Operation(policy);
                    detached.mergeNode(staged, newSdo, path + "[]");
                    execute(detached.changes, detached.projected);
                    work.set(matched, staged);
                } else work.set(matched, incoming);
            }
        }
    }
}
