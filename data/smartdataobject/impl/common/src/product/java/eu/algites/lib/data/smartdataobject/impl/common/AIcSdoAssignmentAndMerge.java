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
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Set;
import eu.algites.lib.data.dataobject.AIiVariantValue;
import eu.algites.lib.data.dataobject.AIiVariantDataObject;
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
        execute(changes, projected, new IdentityHashMap<>());
    }

    private static void execute(List<AIiPreparedChange> changes, IdentityHashMap<Object, Map<String, Object>> projected,
            IdentityHashMap<Object, List<?>> collections) {
        var locRefresh = new IdentityHashMap<Object, Runnable>();
        try (var scope = AIcSdoChangePlanContext.activate(projected, collections, locRefresh)) {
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
        // All affected index views must reflect committed keys before the first observer.
        for (Runnable locInvalidate : locRefresh.values()) locInvalidate.run();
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
        operation.finish();
    }

    private static final class Operation {
        private final AIiSdoMergePolicy policy;
        private final List<AIiPreparedChange> changes = new ArrayList<>();
        private final IdentityHashMap<Object, Map<String, Object>> projected = new IdentityHashMap<>();
        private final IdentityHashMap<Object, Object> visited = new IdentityHashMap<>();
        private final IdentityHashMap<Object, List<?>> collections = new IdentityHashMap<>();
        private record Candidate(Object target, List<?> values, String path) { }
        private final List<Candidate> candidates = new ArrayList<>();
        private final ArrayDeque<Runnable> pending = new ArrayDeque<>();
        private record ImmutableResult(Object source, Object result) { }
        private final IdentityHashMap<Object, ImmutableResult> immutableResults = new IdentityHashMap<>();
        Operation(AIiSdoMergePolicy aPolicy) { policy = aPolicy; }

        private void stageField(AIcSmartDataObject<?, ?> aTarget, String aName, Object aIncoming, String aPath) {
            try {
                changes.add(aTarget.prepareRawAssignment(aName, aIncoming));
                projected.computeIfAbsent(aTarget, ignored -> new LinkedHashMap<>()).put(aName, aIncoming);
            }
            catch (AIxChangeRejectedException error) { throw error; }
            catch (RuntimeException error) { throw new AIxSdoMergeConflictException(aPath, error.getMessage(), error); }
        }

        private boolean mark(Object aTarget, Object aSource, String aPath) {
            Object locPrevious = visited.get(aTarget);
            if (locPrevious == aSource) return false;
            if (locPrevious != null)
                throw new AIxSdoMergeConflictException(aPath, "Shared target has different incoming nodes", null);
            visited.put(aTarget, aSource);
            return true;
        }

        private void stageCollection(Object aTarget, List<?> aValues, String aPath) {
            collections.put(aTarget, aValues);
            candidates.add(new Candidate(aTarget, aValues, aPath));
        }

        @SuppressWarnings({"rawtypes", "unchecked"})
        void finish() {
            while (!pending.isEmpty()) pending.removeFirst().run();
            try (var locScope = AIcSdoChangePlanContext.activate(projected, collections)) {
                for (Candidate locCandidate : candidates) {
                    Object locTarget = locCandidate.target();
                    List locValues = locCandidate.values();
                    try {
                        AIiPreparedChange locChange;
                        if (locTarget instanceof AIcBoundedSet locSet)
                            locChange = locSet.prepareAtomicReplacement(locValues, AIsSmartDataObjectGraphValues::equivalentProjected);
                        else if (locTarget instanceof AIcMultiMappedList locList)
                            locChange = locList.prepareAtomicReplacement(locValues);
                        else locChange = ((AIcBoundedList) locTarget).prepareAtomicReplacement(locValues);
                        List<?> locOriginal = new ArrayList<>((java.util.Collection<?>) locTarget);
                        boolean locChanged = locOriginal.size() != locValues.size();
                        for (int locI = 0; !locChanged && locI < locOriginal.size(); locI++)
                            locChanged = locOriginal.get(locI) != locValues.get(locI);
                        if (locChanged) changes.add(locChange);
                    } catch (RuntimeException aError) {
                        throw new AIxSdoMergeConflictException(locCandidate.path(), aError.getMessage(), aError);
                    }
                }
            }
            execute(changes, projected, collections);
        }

        void mergeNode(AIcSmartDataObject<?, ?> aTarget, AIcSmartDataObject<?, ?> aSource,
                       String aPrefix) {
            aTarget = aTarget.storageOwner();
            aSource = aSource.storageOwner();
            if (aTarget == aSource || !mark(aTarget, aSource, aPrefix)) return;
            Map<String, Object> raw = sourceFields(aSource);
            compatible(aTarget, aSource, raw);
            Map<String, Object> targetRaw = aTarget.rawGraphFields();
            for (var entry : raw.entrySet()) {
                String name = entry.getKey();
                String path = aPrefix.isEmpty() ? name : aPrefix + "." + name;
                Object incoming = entry.getValue();
                if (!targetRaw.containsKey(name)) {
                    stageField(aTarget, name, incoming, path);
                    continue;
                }
                Object existing = targetRaw.get(name);
                Object locResult = mergeValue(existing, incoming, path, policy.valueStrategy(path), false);
                if (locResult != existing) stageField(aTarget, name, locResult, path);
            }
        }

        private Object mergeValue(Object aOld, Object aIncoming, String aPath,
                AIngValueMergeStrategy_1 aStrategy, boolean aImmutableComponent) {
            Objects.requireNonNull(aStrategy, "value strategy");
            if (aOld == aIncoming) return aOld;
            if (aStrategy == AIngValueMergeStrategy_1.REPLACE_VALUE || aIncoming == null ||
                    AIcSmartDataObject.isRawEmptySentinel(aIncoming)) return aIncoming;
            if (aOld instanceof AIcSmartDataObject<?, ?> locOld &&
                    (aIncoming instanceof AIcSmartDataObject<?, ?> || aIncoming instanceof AIcSmartDataObjectProxy<?>)) {
                pending.addLast(() -> mergeNode(locOld, backing((AIiSdoValueSource) aIncoming), aPath));
                return aOld;
            }
            if (aOld instanceof AIcBoundedSet<?> locSet && aIncoming instanceof Set<?> locSource) {
                var locMode = Objects.requireNonNull(policy.listStrategy(aPath, locSet instanceof AIcMultiMappedSet<?>));
                if (locMode == AIngListMergeStrategy_1.REPLACE_REFERENCE) return aIncoming;
                pending.addLast(() -> mergeSet(locSet, locSource, aPath, locMode));
                return aOld;
            }
            if ((aOld instanceof AIcBoundedList<?> || aOld instanceof AIcMultiMappedList<?>) &&
                    aIncoming instanceof List<?> locSource) {
                boolean locMapped = aOld instanceof AIcMultiMappedList<?>;
                var locMode = Objects.requireNonNull(policy.listStrategy(aPath, locMapped));
                if (locMode == AIngListMergeStrategy_1.REPLACE_REFERENCE) return aIncoming;
                pending.addLast(() -> mergeList((List<?>) aOld, locSource, aPath, locMapped, locMode));
                return aOld;
            }
            if (aOld instanceof AIiVariantValue.ObjectValue locOld && aIncoming instanceof AIiVariantValue.ObjectValue locIncoming)
                return immutable(aOld, aIncoming, aPath, () -> {
                    Object locValue = mergeValue(locOld.value(), locIncoming.value(), aPath, AIngValueMergeStrategy_1.MERGE_VALUE, false);
                    return locValue == locOld.value() ? aOld : new AIiVariantValue.ObjectValue((AIiVariantDataObject) locValue);
                });
            if (aOld instanceof AIiVariantValue.ListValue locOld && aIncoming instanceof AIiVariantValue.ListValue locIncoming)
                return immutable(aOld, aIncoming, aPath, () -> mergeVariantList(locOld, locIncoming, aPath));
            if (aOld != null && aOld.getClass() == aIncoming.getClass() && AIsSmartDataObjectChoice.choiceContract(aOld) != null)
                return immutable(aOld, aIncoming, aPath, () -> mergeChoice(aOld, aIncoming, aPath));
            if (aImmutableComponent && ((aOld instanceof List<?> && aIncoming instanceof List<?>) ||
                    (aOld instanceof Set<?> && aIncoming instanceof Set<?>)))
                return immutable(aOld, aIncoming, aPath,
                        () -> mergeImmutableCollection((Collection<?>) aOld, (Collection<?>) aIncoming, aPath));
            return aIncoming;
        }

        private Object immutable(Object aOld, Object aIncoming, String aPath, java.util.function.Supplier<Object> aBuild) {
            var locPrevious = immutableResults.get(aOld);
            if (locPrevious != null) {
                if (locPrevious.source() != aIncoming)
                    throw new AIxSdoMergeConflictException(aPath, "Shared target CHOICE has different incoming nodes", null);
                return locPrevious.result();
            }
            try {
                Object locResult = aBuild.get();
                immutableResults.put(aOld, new ImmutableResult(aIncoming, locResult));
                return locResult;
            } catch (AIxChangeRejectedException aError) { throw aError; }
              catch (RuntimeException aError) { throw new AIxSdoMergeConflictException(aPath, aError.getMessage(), aError); }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private Object mergeVariantList(AIiVariantValue.ListValue aOld, AIiVariantValue.ListValue aIncoming, String aPath) {
            var locMode = Objects.requireNonNull(policy.listStrategy(aPath, false));
            if (locMode == AIngListMergeStrategy_1.REPLACE_REFERENCE) return aIncoming;
            List locWork = new ArrayList<>(aOld.value());
            update(locWork, aIncoming.value(), locMode, null, aPath);
            return sameItems(aOld.value(), locWork) ? aOld : new AIiVariantValue.ListValue(locWork);
        }

        private Object mergeChoice(Object aOld, Object aIncoming, String aPath) {
            List<Object> locComponents = new ArrayList<>();
            boolean locChanged = false;
            for (var locField : AIsSmartDataObjectChoice.fields(aOld.getClass())) {
                Object locPrevious = AIsSmartDataObjectChoice.read(locField, aOld);
                String locName = locField.getter().getName();
                String locPath = aPath + "." + (locName.startsWith("get") ? locName.substring(3) : locField.definition().dataFieldName());
                Object locResult = mergeValue(locPrevious, AIsSmartDataObjectChoice.read(locField, aIncoming),
                        locPath, policy.valueStrategy(locPath), true);
                locComponents.add(locResult);
                locChanged |= locResult != locPrevious;
            }
            return locChanged ? AIsSmartDataObjectChoice.instantiate(aOld.getClass(), locComponents) : aOld;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private Object mergeImmutableCollection(Collection<?> aOld, Collection<?> aIncoming, String aPath) {
            var locMode = Objects.requireNonNull(policy.listStrategy(aPath, false));
            if (locMode == AIngListMergeStrategy_1.REPLACE_REFERENCE) return aIncoming;
            if (locMode == AIngListMergeStrategy_1.PRESERVE_EXISTING_ITEMS) return aOld;
            List locWork = new ArrayList<>(aOld);
            update(locWork, new ArrayList<>(aIncoming), locMode, null, aPath);
            if (aOld instanceof Set<?>) {
                // A normal hash set cannot safely keep graph members with mutable hashes.
                for (Object locItem : aOld) if (AIsSmartDataObjectGraphValues.isGraphNode(locItem))
                    throw new AIxSdoMergeConflictException(aPath, "Graph members require a managed set", null);
                for (Object locItem : aIncoming) if (AIsSmartDataObjectGraphValues.isGraphNode(locItem))
                    throw new AIxSdoMergeConflictException(aPath, "Graph members require a managed set", null);
                if (locMode == AIngListMergeStrategy_1.APPEND_ALL_ITEMS || locMode == AIngListMergeStrategy_1.PREPEND_ALL_ITEMS)
                    locWork = distinct(locWork);
                else if (distinct(locWork).size() != locWork.size())
                    throw new AIxSdoMergeConflictException(aPath, "Duplicate set item", null);
            }
            if (sameItems(new ArrayList<>(aOld), locWork)) return aOld;
            if (aOld instanceof Set<?>) return java.util.Collections.unmodifiableSet(new java.util.LinkedHashSet<>(locWork));
            return java.util.Collections.unmodifiableList(locWork);
        }

        private static boolean sameItems(List<?> aOld, List<?> aNew) {
            if (aOld.size() != aNew.size()) return false;
            for (int locI = 0; locI < aOld.size(); locI++) if (aOld.get(locI) != aNew.get(locI)) return false;
            return true;
        }

        private static boolean contains(Collection<?> aValues, Object aItem) {
            for (Object locOther : aValues)
                if (AIsSmartDataObjectGraphValues.equivalent(aItem, locOther)) return true;
            return false;
        }

        private static List<Object> distinct(Collection<?> aValues) {
            List<Object> locResult = new ArrayList<>();
            for (Object locItem : aValues) if (!contains(locResult, locItem)) locResult.add(locItem);
            return locResult;
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private void mergeList(List<?> aTarget, List<?> aSource, String aPath, boolean aMapped, AIngListMergeStrategy_1 aMode) {
            if (aTarget == aSource || !mark(aTarget, aSource, aPath)) return;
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
                    stageCollection(list, work, aPath);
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
                    stageCollection(list, work, aPath);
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
            if (aTarget == aSource || !mark(aTarget, aSource, aPath) || aMode == AIngListMergeStrategy_1.PRESERVE_EXISTING_ITEMS) return;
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
                    locWork = distinct(locWork);
                }
                stageCollection(aTarget, locWork, aPath);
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
            return mergeValue(aCurrent, aIncoming, aPath + "[]", policy.matchedItemValueStrategy(aPath), true);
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
                        if (!contains(aWork, item) && !contains(accepted, item)) accepted.add(item);
                    aWork.addAll(aMode == AIngListMergeStrategy_1.PREPEND_DISTINCT_ITEMS ? 0 : aWork.size(), accepted);
                    return;
                }
                case REMOVE_MATCHING_ITEMS -> { aWork.removeIf(aItem -> contains(source, aItem)); return; }
                case RETAIN_MATCHING_ITEMS -> { aWork.removeIf(aItem -> !contains(source, aItem)); return; }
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
                            if (!used[i] && AIsSmartDataObjectGraphValues.equivalent(item, original.get(i))) {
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
            if (aKey == null) throw new IllegalArgumentException("Key strategy requires a multi-mapped collection");
            List<Object> incomingKeys = new ArrayList<>();
            for (Object item : source) {
                Object key = aKey.extractKey(item);
                if (key == null) throw new IllegalArgumentException("Required merge key missing for " + aPath);
                if (incomingKeys.contains(key)) throw new IllegalArgumentException("Duplicate incoming merge key: " + key);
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
