package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIcMultiMappedList;
import eu.algites.lib.common.set.AIcBoundedSet;
import eu.algites.lib.common.set.AIcMultiMappedSet;
import eu.algites.lib.common.object.merging.AIngListMergeStrategy_1;
import eu.algites.lib.common.object.merging.AIngValueMergeStrategy_1;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.AIiVariantValue;
import eu.algites.lib.data.smartdataobject.AIiSdoMergePolicy;
import eu.algites.lib.common.list.AIcKeyDefinition;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeKeyConflictException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeMissingKeyValueException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeKeySelectionException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeDuplicateItemException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeIncompatibleStrategyException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeUnsupportedCollectionException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeExecutionException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Behavior and identity parity for every collection policy and immutable CHOICE. */
public final class AItcSdoGraphMergePoliciesTest {
    private static AIcSdoComplexChangeGraphFixture.Node node(String aId) {
        var locNode = new AIcSdoComplexChangeGraphFixture.Node();
        locNode.setId(aId);
        return locNode;
    }

    private record Policy(AIngListMergeStrategy_1 mode, AIngValueMergeStrategy_1 value,
            AIngValueMergeStrategy_1 matched) implements AIiSdoMergePolicy {
        Policy(AIngListMergeStrategy_1 aMode) { this(aMode, AIngValueMergeStrategy_1.MERGE_VALUE, AIngValueMergeStrategy_1.MERGE_VALUE); }
        @Override public AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) { return mode; }
        @Override public AIngValueMergeStrategy_1 valueStrategy(String aPath) { return value; }
        @Override public AIngValueMergeStrategy_1 matchedItemValueStrategy(String aPath) { return matched; }
    }

    private static Collection<Object> collection(boolean aMapped, boolean aSet, List<?> aValues) {
        var locDef = List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true));
        Collection<Object> locResult = aMapped
                ? (aSet ? new AIcMultiMappedSet<Object>(false, locDef) : new AIcMultiMappedList<Object>(false, locDef))
                : (aSet ? new AIcBoundedSet<Object>() : new AIcBoundedList<Object>());
        locResult.addAll(aValues);
        return locResult;
    }

    private static String ids(Collection<?> aValues) {
        var locResult = new StringBuilder();
        for (Object locItem : aValues) locResult.append(((AIcSdoComplexChangeGraphFixture.Node) locItem).getId());
        return locResult.toString();
    }

    @Test public void allPoliciesOnAllManagedCollectionKinds() {
        var locKeyModes = Set.of(AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING,
            AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING,
            AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND,
            AIngListMergeStrategy_1.REMOVE_MATCHING_ITEMS_BY_KEY, AIngListMergeStrategy_1.RETAIN_MATCHING_ITEMS_BY_KEY);
        for (boolean locMapped : new boolean[]{false, true})
            for (boolean locSet : new boolean[]{false, true})
                for (var locMode : AIngListMergeStrategy_1.values()) {
                    String locExpected = switch (locMode) {
                        case REPLACE_REFERENCE, ASSIGN_ITEMS, MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING -> "BD";
                        case APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY -> "ABCBD";
                        case PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY -> "BDABC";
                        case APPEND_ALL_ITEMS -> locSet ? "ABCD" : "ABCBD";
                        case PREPEND_ALL_ITEMS -> locSet ? "BDAC" : "BDABC";
                        case APPEND_DISTINCT_ITEMS, MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING -> "ABCD";
                        case PREPEND_DISTINCT_ITEMS -> "DABC";
                        case MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND, MERGE_MATCHING_ITEMS_ONLY, PRESERVE_EXISTING_ITEMS -> "ABC";
                        case REMOVE_MATCHING_ITEMS, REMOVE_MATCHING_ITEMS_BY_KEY -> "AC";
                        case RETAIN_MATCHING_ITEMS, RETAIN_MATCHING_ITEMS_BY_KEY -> "B";
                        case MERGE_BY_INDEX -> "BDC";
                    };
                    var locTarget = node("target");
                    var locSource = node("source");
                    var locOld = List.of(node("A"), node("B"), node("C"));
                    var locNew = List.of(node("B"), node("D"));
                    var locCurrent = collection(locMapped, locSet, locOld);
                    var locIncoming = collection(locMapped, locSet, locNew);
                    locTarget.setPayload(locCurrent);
                    locSource.setPayload(locIncoming);
                    if (locMode == AIngListMergeStrategy_1.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY ||
                            locMode == AIngListMergeStrategy_1.PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY ||
                            (!locMapped && locKeyModes.contains(locMode)) || (locMapped && !locSet &&
                            (locMode == AIngListMergeStrategy_1.APPEND_ALL_ITEMS || locMode == AIngListMergeStrategy_1.PREPEND_ALL_ITEMS))) {
                        if (!locMapped)
                            Assert.expectThrows(AIxSdoMergeUnsupportedCollectionException.class,
                                    () -> locTarget.mergeReferencesFrom(locSource, new Policy(locMode)));
                        else
                            Assert.expectThrows(AIxSdoMergeKeyConflictException.class,
                                    () -> locTarget.mergeReferencesFrom(locSource, new Policy(locMode)));
                        Assert.assertEquals(locTarget.getId(), "target");
                        Assert.assertEquals(ids(locCurrent), "ABC");
                        continue;
                    }
                    locTarget.mergeReferencesFrom(locSource, new Policy(locMode));
                    var locResult = (Collection<?>) locTarget.getPayload();
                    Assert.assertEquals(ids(locResult), locExpected, locMode.name());
                    Assert.assertSame(locResult, locMode == AIngListMergeStrategy_1.REPLACE_REFERENCE ? locIncoming : locCurrent);
                    Assert.assertEquals(ids(locIncoming), "BD");
                    if (locMode == AIngListMergeStrategy_1.MERGE_BY_INDEX) {
                        Assert.assertSame(new ArrayList<>(locResult).get(0), locOld.get(0));
                        Assert.assertSame(new ArrayList<>(locResult).get(1), locOld.get(1));
                    }
                    if (locKeyModes.contains(locMode) && locMode != AIngListMergeStrategy_1.REMOVE_MATCHING_ITEMS_BY_KEY &&
                            locMode != AIngListMergeStrategy_1.RETAIN_MATCHING_ITEMS_BY_KEY)
                        Assert.assertSame(locResult.stream().filter(aItem -> ((AIcSdoComplexChangeGraphFixture.Node) aItem).getId().equals("B"))
                                .findFirst().orElseThrow(), locOld.get(1));
                }
    }

    @Test public void keyOverlapStrategiesRespectOrderAndAllowRepeatedKeysWithinEachSide() {
        var locDefinition = new AIcKeyDefinition<Object, String>("Group",
                aItem -> ((String) aItem).substring(0, 1), false);
        for (boolean locSet : new boolean[]{false, true}) {
            for (var locMode : List.of(AIngListMergeStrategy_1.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY,
                    AIngListMergeStrategy_1.PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY)) {
                Collection<Object> locCurrent = locSet ? new AIcMultiMappedSet<Object>(false, List.of(locDefinition))
                        : new AIcMultiMappedList<Object>(false, List.of(locDefinition));
                Collection<Object> locIncoming = locSet ? new AIcMultiMappedSet<Object>(false, List.of(locDefinition))
                        : new AIcMultiMappedList<Object>(false, List.of(locDefinition));
                locCurrent.addAll(List.of("a1", "a2"));
                locIncoming.addAll(List.of("b1", "b2"));
                var locTarget = node("old");
                var locSource = node("new");
                locTarget.setPayload(locCurrent);
                locSource.setPayload(locIncoming);
                locTarget.mergeReferencesFrom(locSource, new Policy(locMode));
                var locExpected = locMode == AIngListMergeStrategy_1.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY
                        ? List.of("a1", "a2", "b1", "b2") : List.of("b1", "b2", "a1", "a2");
                Assert.assertEquals(new ArrayList<>(locCurrent), locExpected);
                Assert.assertSame(locTarget.getPayload(), locCurrent);
                Assert.assertEquals(new ArrayList<>(locIncoming), List.of("b1", "b2"));

                locSource.setId("rejected");
                locIncoming.clear();
                locIncoming.add("a3");
                var locError = Assert.expectThrows(AIxSdoMergeKeyConflictException.class,
                        () -> locTarget.mergeReferencesFrom(locSource, new Policy(locMode)));
                Assert.assertEquals(locError.getPath(), "Payload");
                Assert.assertEquals(locError.getKeyId(), "Group");
                Assert.assertEquals(locError.getKeyValue(), "a");
                Assert.assertEquals(locTarget.getId(), "new");
                Assert.assertEquals(new ArrayList<>(locCurrent), locExpected);
            }
        }
    }

    @Test public void everyAppendAndPrependChecksAllDeclaredUniqueKeys() {
        var locGroup = new AIcKeyDefinition<Object, String>("Group",
                aItem -> ((String) aItem).substring(0, 1), false);
        var locUnique = new AIcKeyDefinition<Object, String>("Unique",
                aItem -> ((String) aItem).substring(1), true);
        for (boolean locSet : new boolean[]{false, true}) {
            for (var locMode : List.of(AIngListMergeStrategy_1.APPEND_ALL_ITEMS,
                    AIngListMergeStrategy_1.PREPEND_ALL_ITEMS, AIngListMergeStrategy_1.APPEND_DISTINCT_ITEMS,
                    AIngListMergeStrategy_1.PREPEND_DISTINCT_ITEMS,
                    AIngListMergeStrategy_1.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY,
                    AIngListMergeStrategy_1.PREPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY)) {
                Collection<Object> locCurrent = locSet
                        ? new AIcMultiMappedSet<Object>(false, List.of(locGroup, locUnique))
                        : new AIcMultiMappedList<Object>(false, List.of(locGroup, locUnique));
                locCurrent.add("a1");
                var locIncoming = new AIcBoundedList<Object>();
                locIncoming.add("b1");
                Collection<Object> locSourceCollection = locSet ? new AIcBoundedSet<>() : locIncoming;
                if (locSet) locSourceCollection.add("b1");
                var locTarget = node("old");
                var locSource = node("new");
                locTarget.setPayload(locCurrent);
                locSource.setPayload(locSourceCollection);
                var locPolicy = new AIiSdoMergePolicy() {
                    @Override public AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) { return locMode; }
                    @Override public String mergeKeyId(String aPath) { return "Group"; }
                };
                var locError = Assert.expectThrows(AIxSdoMergeKeyConflictException.class,
                        () -> locTarget.mergeReferencesFrom(locSource, locPolicy));
                Assert.assertEquals(locError.getKeyId(), "Unique");
                Assert.assertEquals(locError.getKeyValue(), "1");
                Assert.assertEquals(new ArrayList<>(locCurrent), List.of("a1"));
                Assert.assertEquals(locTarget.getId(), "old");
            }
        }
    }

    @Test public void optionalKeysAndMissingRequiredKeysAreDistinguished() {
        var locOptional = new AIcKeyDefinition<Object, String>("Optional",
                aItem -> null, false, false);
        var locRequired = new AIcKeyDefinition<Object, String>("Required",
                aItem -> "missing".equals(aItem) ? null : aItem.toString(), true);
        var locTarget = node("old");
        var locSource = node("new");
        var locCurrent = new AIcMultiMappedList<Object>(false, List.of(locOptional, locRequired));
        locCurrent.add("a");
        var locIncoming = new AIcBoundedList<Object>();
        locIncoming.add("b");
        locTarget.setPayload(locCurrent);
        locSource.setPayload(locIncoming);
        var locPolicy = new AIiSdoMergePolicy() {
            @Override public AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) {
                return AIngListMergeStrategy_1.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY;
            }
            @Override public String mergeKeyId(String aPath) { return "Optional"; }
        };
        locTarget.mergeReferencesFrom(locSource, locPolicy);
        Assert.assertEquals(new ArrayList<>(locCurrent), List.of("a", "b"));
        locIncoming.clear();
        locIncoming.add("missing");
        var locError = Assert.expectThrows(AIxSdoMergeMissingKeyValueException.class,
                () -> locTarget.mergeReferencesFrom(locSource, locPolicy));
        Assert.assertEquals(locError.getKeyId(), "Required");
        Assert.assertEquals(new ArrayList<>(locCurrent), List.of("a", "b"));
        Assert.expectThrows(AIxSdoMergeKeySelectionException.class, () -> locTarget.mergeReferencesFrom(locSource,
                new Policy(AIngListMergeStrategy_1.APPEND_FAIL_ON_ITEMS_MATCHING_BY_KEY)));
        Assert.expectThrows(AIxSdoMergeIncompatibleStrategyException.class, () -> locTarget.mergeReferencesFrom(locSource,
                new Policy(null)));
        var locFailure = new IllegalStateException("unexpected policy failure");
        var locExecutionError = Assert.expectThrows(AIxSdoMergeExecutionException.class,
                () -> locTarget.mergeReferencesFrom(locSource, new AIiSdoMergePolicy() {
                    @Override public AIngValueMergeStrategy_1 valueStrategy(String aPath) { throw locFailure; }
                }));
        Assert.assertSame(locExecutionError.getCause(), locFailure);
    }

    @Test public void indirectKeyChangeIsRejectedBeforeCommitWithoutChangingCollection() {
        var locTarget = node("old");
        var locSource = node("new");
        var locA = node("A");
        var locB = node("B");
        var locCurrent = new AIcMultiMappedList<Object>(false,
                List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true)));
        locCurrent.addAll(List.of(locA, locB));
        var locView = locCurrent.<String>mapByKeyId("ById");
        locTarget.setPayload(locCurrent);
        locTarget.setNext(locA);
        locSource.setNext(node("B"));
        var locError = Assert.expectThrows(AIxSdoMergeKeyConflictException.class,
                () -> locTarget.mergeReferencesFrom(locSource));
        Assert.assertEquals(locError.getKeyId(), "ById");
        Assert.assertEquals(locError.getKeyValue(), "B");
        Assert.assertEquals(locTarget.getId(), "old");
        Assert.assertEquals(locA.getId(), "A");
        Assert.assertEquals(locView.get("A"), List.of(locA));
    }

    @Test public void valueReplacementOverridesCollectionPolicyAndMatchedReplacement() {
        for (boolean locMapped : new boolean[]{false, true})
            for (boolean locSet : new boolean[]{false, true}) {
                var locTarget = node("target");
                var locSource = node("source");
                var locOld = node("old");
                var locNew = node("new");
                var locCurrent = collection(locMapped, locSet, List.of(locOld));
                var locIncoming = collection(locMapped, locSet, List.of(locNew));
                locTarget.setPayload(locCurrent);
                locSource.setPayload(locIncoming);
                locTarget.mergeReferencesFrom(locSource, new Policy(AIngListMergeStrategy_1.PRESERVE_EXISTING_ITEMS,
                        AIngValueMergeStrategy_1.REPLACE_VALUE, AIngValueMergeStrategy_1.MERGE_VALUE));
                Assert.assertSame(locTarget.getPayload(), locIncoming);
                locTarget.setPayload(locCurrent);
                locTarget.mergeReferencesFrom(locSource, new Policy(AIngListMergeStrategy_1.MERGE_BY_INDEX,
                        AIngValueMergeStrategy_1.MERGE_VALUE, AIngValueMergeStrategy_1.REPLACE_VALUE));
                Assert.assertSame(locTarget.getPayload(), locCurrent);
                Assert.assertSame(locCurrent.iterator().next(), locNew);
                Assert.assertEquals(locOld.getId(), "old");
            }
    }

    public sealed interface Branch extends AIiDataObject permits NodeBranch, ScalarBranch, CollectionBranch { }
    public record NodeBranch(String label, AIcSdoComplexChangeGraphFixture.GraphNode child) implements Branch {
        @AIaDataObjectField(dataFieldName="label", order=0) public String getLabel() { return label; }
        @AIaDataObjectField(dataFieldName="node", order=1) public AIcSdoComplexChangeGraphFixture.GraphNode getNode() { return child; }
    }
    public record ScalarBranch(String text) implements Branch {
        @AIaDataObjectField(dataFieldName="text", order=0) public String getText() { return text; }
    }

    @Test public void choiceSameBranchRebuildsOnceAndMergesCyclicChild() {
        var locTarget = node("target");
        var locSource = node("source");
        var locChild = node("old");
        var locIncoming = node("new");
        var locOldChoice = new NodeBranch("old label", locChild);
        var locNewChoice = new NodeBranch("new label", locIncoming);
        locTarget.setPayload(locOldChoice);
        locChild.setPayload(locOldChoice);
        locChild.setNext(locTarget);
        locSource.setPayload(locNewChoice);
        locIncoming.setPayload(locNewChoice);
        locIncoming.setNext(locSource);
        locTarget.mergeReferencesFrom(locSource);
        var locResult = (NodeBranch) locTarget.getPayload();
        Assert.assertSame(locResult, locChild.getPayload());
        Assert.assertNotSame(locResult, locOldChoice);
        Assert.assertNotSame(locResult, locNewChoice);
        Assert.assertEquals(locResult.label(), "new label");
        Assert.assertSame(locResult.child(), locChild);
        Assert.assertEquals(locChild.getId(), "new");
        Assert.assertSame(locChild.getNext(), locTarget);
        locSource.setPayload(new ScalarBranch("changed branch"));
        locTarget.mergeReferencesFrom(locSource);
        Assert.assertSame(locTarget.getPayload(), locSource.getPayload());
    }

    @Test public void variantValueListMergesObjectAlternativesAndBackReference() {
        var locTarget = node("target");
        var locSource = node("source");
        var locOld = new AIcVariantSmartDataObject();
        var locNew = new AIcVariantSmartDataObject();
        locOld.setField("value", "old");
        locNew.setField("value", "new");
        locOld.setField("back", locOld);
        locNew.setField("back", locNew);
        var locOldList = new AIiVariantValue.ListValue(List.of(new AIiVariantValue.ObjectValue(locOld)));
        var locNewList = new AIiVariantValue.ListValue(List.of(new AIiVariantValue.ObjectValue(locNew)));
        locTarget.setPayload(locOldList);
        locSource.setPayload(locNewList);
        locTarget.mergeReferencesFrom(locSource, new Policy(AIngListMergeStrategy_1.MERGE_BY_INDEX));
        Assert.assertSame(locTarget.getPayload(), locOldList);
        Assert.assertEquals(locOld.getRawValue("value"), "new");
        Assert.assertSame(locOld.getRawValue("back"), locOld);
        Assert.assertSame(locNew.getRawValue("back"), locNew);
    }

    public record CollectionBranch(AIcBoundedList<Object> items, AIcBoundedSet<Object> unique) implements Branch {
        @AIaDataObjectField(dataFieldName="items", order=0) public AIcBoundedList<Object> getItems() { return items; }
        @AIaDataObjectField(dataFieldName="unique", order=1) public AIcBoundedSet<Object> getUnique() { return unique; }
    }

    @SuppressWarnings("unchecked")
    @Test public void choiceManagedListAndSetShareMergedChild() {
        var locTarget = node("target");
        var locSource = node("source");
        var locChild = node("old");
        var locIncoming = node("new");
        var locList = (AIcBoundedList<Object>) collection(false, false, List.of(locChild, locChild));
        var locSet = (AIcBoundedSet<Object>) collection(false, true, List.of(locChild));
        var locChoice = new CollectionBranch(locList, locSet);
        locTarget.setPayload(locChoice);
        locSource.setPayload(new CollectionBranch(
                (AIcBoundedList<Object>) collection(false, false, List.of(locIncoming, locIncoming)),
                (AIcBoundedSet<Object>) collection(false, true, List.of(locIncoming))));
        locChild.setNext(locTarget);
        locIncoming.setNext(locSource);
        locTarget.mergeReferencesFrom(locSource, new Policy(AIngListMergeStrategy_1.MERGE_BY_INDEX));
        Assert.assertSame(locTarget.getPayload(), locChoice);
        Assert.assertSame(locList.get(0), locChild);
        Assert.assertSame(locList.get(1), locChild);
        Assert.assertSame(locSet.iterator().next(), locChild);
        Assert.assertSame(locChild.getNext(), locTarget);
        Assert.assertEquals(locChild.getId(), "new");
    }

    @Test public void setPreflightConsidersAllMemberUpdatesTogether() {
        var locTarget = node("target");
        var locSource = node("source");
        var locA = node("A");
        var locB = node("B");
        var locSet = collection(false, true, List.of(locA, locB));
        locTarget.setPayload(locSet);
        locTarget.setNext(locA);
        locTarget.setAlias(locB);
        locSource.setNext(node("C"));
        locSource.setAlias(node("C"));
        Assert.expectThrows(AIxSdoMergeDuplicateItemException.class,
                () -> locTarget.mergeReferencesFrom(locSource));
        Assert.assertEquals(locTarget.getId(), "target");
        Assert.assertEquals(locA.getId(), "A");
        Assert.assertEquals(locB.getId(), "B");
        locSource.setNext(node("B"));
        locSource.setAlias(node("A"));
        locTarget.mergeReferencesFrom(locSource);
        Assert.assertSame(new ArrayList<>(locSet).get(0), locA);
        Assert.assertSame(new ArrayList<>(locSet).get(1), locB);
        Assert.assertEquals(locA.getId(), "B");
        Assert.assertEquals(locB.getId(), "A");
    }
}
