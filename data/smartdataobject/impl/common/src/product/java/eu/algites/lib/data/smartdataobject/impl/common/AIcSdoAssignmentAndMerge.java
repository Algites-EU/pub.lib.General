package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.set.AIcBoundedSet;
import eu.algites.lib.common.set.AIcMultiMappedSet;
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
import eu.algites.lib.common.object.merging.AIngListMergeStrategy_1;
import eu.algites.lib.common.object.merging.AIngValueMergeStrategy_1;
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
        if (source instanceof AIcSmartDataObject<?, ?> sdo) return sdo.storageOwner();
        if (source instanceof AIcSmartDataObjectProxy<?> proxy) return proxy.sdoBackingObject().storageOwner();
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
        } else if (target instanceof AIcVariantSmartDataObject && source instanceof AIcVariantSmartDataObject) {
            var locTargetIdentity = ((AIcVariantSmartDataObject) target).getSchemaIdentity();
            var locSourceIdentity = ((AIcVariantSmartDataObject) source).getSchemaIdentity();
            if (!AIsSmartDataObjectSchemaBindings.sameIdentity(locTargetIdentity, locSourceIdentity))
                throw new AIxSdoIncompatibleSourceException("Different variant schema identities");
        } else if (target.getClass() != source.getClass()) {
            throw new AIxSdoIncompatibleSourceException("Different SDO types without common read-contract bindings");
        }
        var targetMetadata = target._getMetadata();
        var sourceMetadata = source._getMetadata();
        for (String name : values.keySet()) {
            var from = sourceMetadata.getField(name);
            var to = targetMetadata.getField(name);
            if (from == null || to == null ||
                    !to.getDataFieldName().equals(from.getDataFieldName()))
                throw new AIxSdoIncompatibleSourceException("Incompatible SDO field: " + name);
            Class<?> sourceType = from.getValueClass();
            Class<?> targetType = to.getValueClass();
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

        private void stageField(AIcSmartDataObject<?, ?> aTarget, String aName, Object aIncoming, String aPath) {
            try {
                changes.add(aTarget.prepareRawAssignment(aName, aIncoming));
                projected.computeIfAbsent(aTarget, ignored -> new LinkedHashMap<>()).put(aName, aIncoming);
            }
            catch (AIxChangeRejectedException error) { throw error; }
            catch (RuntimeException error) { throw new AIxSdoMergeConflictException(aPath, error.getMessage(), error); }
        }

        private boolean mark(Object aTarget, Object aSource) {
            IdentityHashMap<Object, Boolean> sources = visited.computeIfAbsent(aTarget, key -> new IdentityHashMap<>());
            return sources.put(aSource, true) == null;
        }

        void mergeNode(AIcSmartDataObject<?, ?> aTarget, AIcSmartDataObject<?, ?> aSource,
                       String aPrefix) {
            if (aTarget == aSource || !mark(aTarget, aSource)) return;
            Map<String, Object> raw = sourceFields(aSource);
            compatible(aTarget, aSource, raw);
            Map<String, Object> targetRaw = aTarget.rawGraphFields();
            for (var entry : raw.entrySet()) {
                String name = entry.getKey();
                String path = aPrefix.isEmpty() ? name : aPrefix + "." + name;
                Object incoming = entry.getValue();
                Object existing = targetRaw.get(name);
                if (!targetRaw.containsKey(name) || incoming == null ||
                        AIcSmartDataObject.isRawEmptySentinel(incoming)) {
                    stageField(aTarget, name, incoming, path);
                } else if (existing instanceof AIcSmartDataObject<?, ?> previous &&
                        incoming instanceof AIcSmartDataObject<?, ?> next &&
                        policy.valueStrategy(path) == AIngValueMergeStrategy_1.MERGE_VALUE) {
                    mergeNode(previous, next, path);
                } else if (existing instanceof AIcBoundedSet<?> locSet && incoming instanceof java.util.Set<?> locIncoming) {
                    var locMode = Objects.requireNonNull(policy.listStrategy(path, locSet instanceof AIcMultiMappedSet<?>));
                    if (locMode == AIngListMergeStrategy_1.REPLACE_REFERENCE) stageField(aTarget, name, incoming, path);
                    else mergeSet(locSet, locIncoming, path, locMode);
                } else if (existing instanceof AIcMultiMappedList<?> mapped && incoming instanceof List<?> sourceList) {
                    var locStrategy = Objects.requireNonNull(policy.listStrategy(path, true));
                    if (locStrategy == AIngListMergeStrategy_1.REPLACE_REFERENCE)
                        stageField(aTarget, name, incoming, path);
                    else mergeList(mapped, sourceList, path, true, locStrategy);
                } else if (existing instanceof AIcBoundedList<?> bounded && incoming instanceof List<?> sourceList) {
                    var locStrategy = Objects.requireNonNull(policy.listStrategy(path, false));
                    if (locStrategy == AIngListMergeStrategy_1.REPLACE_REFERENCE)
                        stageField(aTarget, name, incoming, path);
                    else mergeList(bounded, sourceList, path, false, locStrategy);
                } else {
                    stageField(aTarget, name, incoming, path);
                }
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private void mergeList(List<?> aTarget, List<?> aSource, String aPath, boolean aMapped, AIngListMergeStrategy_1 aMode) {
            if (aTarget == aSource || !mark(aTarget, aSource)) return;
            AIngListMergeStrategy_1 mode = aMode;
            if (mode == AIngListMergeStrategy_1.PRESERVE_EXISTING_ITEMS) return;
            if (mode == AIngListMergeStrategy_1.REPLACE_REFERENCE)
                throw new IllegalArgumentException("REPLACE must be handled at the SDO field level: " + aPath);
            if (aMapped) {
                AIcMultiMappedList list = (AIcMultiMappedList) aTarget;
                AIiKeyDefinition key = requiresKey(mode)
                        ? chooseKey(list, aPath) : null;
                try {
                    List work = new ArrayList(list);
                    update(work, aSource, mode, key, aPath);
                    changes.add(list.prepareAtomicReplacement(work));
                } catch (AIxChangeRejectedException rejected) { throw rejected; }
                  catch (RuntimeException failure) {
                    throw new AIxSdoMergeConflictException(aPath, failure.getMessage(), failure);
                }
            } else {
                if (requiresKey(mode))
                    throw new AIxSdoMergeConflictException(aPath,
                            "MERGE_BY_KEY requires a MultiMappedList", null);
                try {
                    AIcBoundedList list = (AIcBoundedList) aTarget;
                    List work = new ArrayList(list);
                    update(work, aSource, mode, null, aPath);
                    changes.add(list.prepareAtomicReplacement(work));
                } catch (AIxChangeRejectedException rejected) { throw rejected; }
                  catch (RuntimeException failure) {
                    throw new AIxSdoMergeConflictException(aPath, failure.getMessage(), failure);
                }
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private AIiKeyDefinition chooseKey(AIcMultiMappedList<?> aList, String aPath) {
            return chooseKey(aList.getKeyDefinitions(), aPath);
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private void mergeSet(AIcBoundedSet aTarget, java.util.Set<?> aSource, String aPath, AIngListMergeStrategy_1 aMode) {
            if (aTarget == aSource || !mark(aTarget, aSource) || aMode == AIngListMergeStrategy_1.PRESERVE_EXISTING_ITEMS) return;
            try {
                AIiKeyDefinition locKey = null;
                if (requiresKey(aMode)) {
                    if (!(aTarget instanceof AIcMultiMappedSet locMapped))
                        throw new IllegalArgumentException("Key strategy requires a MultiMappedSet");
                    locKey = chooseKey(locMapped.getKeyDefinitions(), aPath);
                }
                List locWork = new ArrayList(aTarget);
                update(locWork, new ArrayList<>(aSource), aMode, locKey, aPath);
                if (aMode == AIngListMergeStrategy_1.APPEND_ALL_ITEMS || aMode == AIngListMergeStrategy_1.PREPEND_ALL_ITEMS) {
                    List locDistinct = new ArrayList();
                    for (Object locItem : locWork) if (!locDistinct.contains(locItem)) locDistinct.add(locItem);
                    locWork = locDistinct;
                }
                changes.add(aTarget.prepareAtomicReplacement(locWork));
            } catch (AIxChangeRejectedException aRejected) { throw aRejected; }
            catch (RuntimeException aFailure) {
                throw new AIxSdoMergeConflictException(aPath, aFailure.getMessage(), aFailure);
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private AIiKeyDefinition chooseKey(List<?> aDefinitions, String aPath) {
            String requested = policy.mergeKeyId(aPath);
            List<AIiKeyDefinition> candidates = new ArrayList<>();
            for (Object value : aDefinitions) {
                AIiKeyDefinition definition = (AIiKeyDefinition) value;
                if (definition.isUnique() && definition.isRequired()) {
                    if (requested == null || requested.equals(definition.getId())) candidates.add(definition);
                }
            }
            if (candidates.size() != 1)
                throw new AIxSdoMergeConflictException(aPath,
                        "Ambiguous or missing required unique merge key; select mergeKeyId or another list strategy", null);
            return candidates.get(0);
        }

        private static boolean requiresKey(AIngListMergeStrategy_1 aMode) {
            return switch (aMode) {
                case MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING, MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING,
                     MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND, REMOVE_MATCHING_ITEMS_BY_KEY,
                     RETAIN_MATCHING_ITEMS_BY_KEY -> true;
                default -> false;
            };
        }

        private Object mergeItem(Object aCurrent, Object aIncoming, String aPath) {
            if (aCurrent == aIncoming) return aCurrent;
            if (policy.matchedItemValueStrategy(aPath) == AIngValueMergeStrategy_1.MERGE_VALUE &&
                    aCurrent instanceof AIcSmartDataObject<?, ?> oldSdo &&
                    aIncoming instanceof AIcSmartDataObject<?, ?> newSdo) {
                AIcSmartDataObject<?, ?> staged = oldSdo.deepClone();
                Operation detached = new Operation(policy);
                detached.mergeNode(staged, newSdo, aPath + "[]");
                execute(detached.changes, detached.projected);
                return staged;
            }
            return aIncoming;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private void update(List aWork, List<?> aSource, AIngListMergeStrategy_1 aMode,
                            AIiKeyDefinition aKey, String aPath) {
            List<?> source = new ArrayList<>(aSource);
            switch (aMode) {
                case ASSIGN_ITEMS -> { aWork.clear(); aWork.addAll(source); return; }
                case APPEND_ALL_ITEMS -> { aWork.addAll(source); return; }
                case PREPEND_ALL_ITEMS -> { aWork.addAll(0, source); return; }
                case APPEND_DISTINCT_ITEMS, PREPEND_DISTINCT_ITEMS -> {
                    List accepted = new ArrayList();
                    for (Object item : source)
                        if (!aWork.contains(item) && !accepted.contains(item)) accepted.add(item);
                    aWork.addAll(aMode == AIngListMergeStrategy_1.PREPEND_DISTINCT_ITEMS ? 0 : aWork.size(), accepted);
                    return;
                }
                case REMOVE_MATCHING_ITEMS -> { aWork.removeIf(source::contains); return; }
                case RETAIN_MATCHING_ITEMS -> { aWork.retainAll(source); return; }
                case MERGE_BY_INDEX -> {
                    for (int i = 0; i < source.size(); i++)
                        if (i < aWork.size()) aWork.set(i, mergeItem(aWork.get(i), source.get(i), aPath));
                        else aWork.add(source.get(i));
                    return;
                }
                case MERGE_MATCHING_ITEMS_ONLY -> {
                    List original = new ArrayList(aWork);
                    boolean[] used = new boolean[original.size()];
                    for (Object item : source)
                        for (int i = 0; i < original.size(); i++)
                            if (!used[i] && Objects.equals(item, original.get(i))) {
                                used[i] = true;
                                aWork.set(i, mergeItem(aWork.get(i), item, aPath));
                                break;
                            }
                    return;
                }
                case PRESERVE_EXISTING_ITEMS -> { return; }
                case REPLACE_REFERENCE -> throw new IllegalArgumentException("Reference replacement requires a field");
                default -> { }
            }
            List<Object> incomingKeys = new ArrayList<>();
            for (Object item : source) {
                Object key = aKey.extractKey(item);
                if (key == null) throw new IllegalArgumentException("Required merge key missing for " + aPath);
                incomingKeys.add(key);
            }
            if (aMode == AIngListMergeStrategy_1.REMOVE_MATCHING_ITEMS_BY_KEY) {
                aWork.removeIf(item -> incomingKeys.contains(aKey.extractKey(item))); return;
            }
            if (aMode == AIngListMergeStrategy_1.RETAIN_MATCHING_ITEMS_BY_KEY ||
                    aMode == AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING)
                aWork.removeIf(item -> !incomingKeys.contains(aKey.extractKey(item)));
            if (aMode == AIngListMergeStrategy_1.RETAIN_MATCHING_ITEMS_BY_KEY) return;
            for (int j = 0; j < source.size(); j++) {
                Object incoming = source.get(j), incomingKey = incomingKeys.get(j);
                int matched = -1;
                for (int i = 0; i < aWork.size(); i++) {
                    if (Objects.equals(incomingKey, aKey.extractKey(aWork.get(i)))) {
                        if (matched >= 0) throw new IllegalArgumentException("Ambiguous merge key: " + incomingKey);
                        matched = i;
                    }
                }
                if (matched < 0) {
                    if (aMode != AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND) aWork.add(incoming);
                } else aWork.set(matched, mergeItem(aWork.get(matched), incoming, aPath));
            }
        }
    }
}
