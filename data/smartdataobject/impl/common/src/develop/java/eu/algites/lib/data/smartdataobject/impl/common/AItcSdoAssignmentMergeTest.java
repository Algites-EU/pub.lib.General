package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIcMultiMappedList;
import eu.algites.lib.data.smartdataobject.AIiSdoMergePolicy;
import eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeKeyConflictException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeKeySelectionException;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeSharedTargetConflictException;
import eu.algites.lib.common.object.change.AIiChangeListener;
import eu.algites.lib.common.object.change.AIxChangeRejectedException;
import eu.algites.lib.common.object.change.AIxChangeNotificationException;
import java.util.ArrayList;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Regression tests for raw assignment, proxy sources and cyclic merge. */
public final class AItcSdoAssignmentMergeTest {
    private static AIcSdoComplexChangeGraphFixture.Node newNode(String aId) {
        var result = new AIcSdoComplexChangeGraphFixture.Node();
        result.setId(aId);
        return result;
    }

    @Test public void assignmentFromProxyPreservesAbsentFieldsAndSourceReferences() {
        var target = newNode("target");
        var oldNext = newNode("preserved");
        target.setNext(oldNext);
        var source = newNode("source");
        target.assignReferencesFrom(source.getReadOnlyProxy());
        Assert.assertEquals(target.getId(), "source");
        Assert.assertSame(target.getNext(), oldNext);
        source.setNext(oldNext);
        target.assignReferencesFrom(source.getReadOnlyProxy());
        Assert.assertSame(target.getNext(), oldNext);
    }

    @Test public void deepAssignmentFromProxyDoesNotRetainMutableSourceNodes() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var target = newNode("target");
        target.assignFromDeepCloneOf(nodes.get(0).getReadOnlyProxy());
        Assert.assertEquals(target.getId(), "node-0");
        Assert.assertNotSame(target.getNext(), nodes.get(1));
        Assert.assertEquals(((AIcSdoComplexChangeGraphFixture.Node) target.getNext()).getId(), "node-1");
        nodes.get(1).setId("original-only");
        Assert.assertEquals(((AIcSdoComplexChangeGraphFixture.Node) target.getNext()).getId(), "node-1");
    }

    @Test public void recursiveMergeTraversesMultipleCyclesWithoutReplacingNestedTarget() {
        var targetNodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var sourceNodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        sourceNodes.get(4).setId("source-node-4");
        var nestedTarget = targetNodes.get(0).getNext();
        targetNodes.get(0).mergeReferencesFrom(sourceNodes.get(0).getReadOnlyProxy(), AIiSdoMergePolicy.standard());
        Assert.assertSame(targetNodes.get(0).getNext(), nestedTarget);
        Assert.assertEquals(targetNodes.get(4).getId(), "source-node-4");
    }

    @Test public void boundedMergeAppendsDistinctUsingSingleListTransaction() {
        var target = newNode("target");
        var source = newNode("source");
        var targetItems = new AIcBoundedList<Object>();
        targetItems.addAll(List.of("one", "two"));
        var sourceItems = new AIcBoundedList<Object>();
        sourceItems.addAll(List.of("two", "three"));
        target.setPayload(targetItems);
        source.setPayload(sourceItems);
        target.mergeReferencesFrom(source, AIiSdoMergePolicy.standard());
        Assert.assertSame(target.getPayload(), targetItems);
        Assert.assertEquals(targetItems, List.of("one", "two", "three"));
    }

    @Test public void multiIndexConflictRejectsWholeCandidateAndKeepsExistingViews() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var targetList = AIcSdoComplexChangeGraphFixture.makeDualIndexedList(nodes);
        var target = newNode("holder");
        target.setPayload(targetList);
        var byId = targetList.<String>mapByKeyId("ById");
        var byAlias = targetList.<String>mapByKeyId("ByAliasId");
        var source = newNode("holder");
        var clone = nodes.get(0).deepClone();
        var alias = (AIcSdoComplexChangeGraphFixture.Node) clone.getAlias();
        alias.setId(((AIcSdoComplexChangeGraphFixture.Node) nodes.get(1).getAlias()).getId());
        var sourceList = new AIcMultiMappedList<Object>(false,
                List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true),
                        new AIcSdoResolvedKeyDefinition("ByAliasId", new String[]{"Alias.Id"}, true)));
        sourceList.add(clone);
        source.setPayload(sourceList);
        var policy = new AIiSdoMergePolicy() {
            @Override public String mergeKeyId(String path) { return "ById"; }
        };
        Assert.expectThrows(AIxSdoMergeKeyConflictException.class,
                () -> target.mergeReferencesFrom(source.getReadOnlyProxy(), policy));
        Assert.assertSame(targetList.get(0), nodes.get(0));
        Assert.assertEquals(byId.get("node-0"), List.of(nodes.get(0)));
        Assert.assertEquals(byAlias.get(((AIcSdoComplexChangeGraphFixture.Node) nodes.get(0).getAlias()).getId()),
                List.of(nodes.get(0)));
    }

    @Test public void ambiguousMergeKeyIsRejectedWithoutAnyListMutation() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var targetList = AIcSdoComplexChangeGraphFixture.makeDualIndexedList(nodes);
        var target = newNode("holder");
        target.setPayload(targetList);
        var source = newNode("holder");
        var sourceList = new AIcMultiMappedList<Object>(false,
                List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true),
                        new AIcSdoResolvedKeyDefinition("ByAliasId", new String[]{"Alias.Id"}, true)));
        sourceList.add(nodes.get(2).deepClone());
        source.setPayload(sourceList);
        Assert.expectThrows(AIxSdoMergeKeySelectionException.class,
                () -> target.mergeReferencesFrom(source, AIiSdoMergePolicy.standard()));
        Assert.assertEquals(targetList.size(), 2);
    }
    @Test public void lateMergeIndexConflictLeavesEarlierFieldUnmodified() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var indexed = AIcSdoComplexChangeGraphFixture.makeDualIndexedList(nodes);
        var target = newNode("OLD");
        target.setPayload(indexed);
        var byId = indexed.<String>mapByKeyId("ById");
        var source = newNode("NEW");
        var incoming = nodes.get(0).deepClone();
        ((AIcSdoComplexChangeGraphFixture.Node) incoming.getAlias()).setId(
                ((AIcSdoComplexChangeGraphFixture.Node) nodes.get(1).getAlias()).getId());
        var sourceList = new AIcMultiMappedList<Object>(false,
                List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true),
                        new AIcSdoResolvedKeyDefinition("ByAliasId", new String[]{"Alias.Id"}, true)));
        sourceList.add(incoming);
        source.setPayload(sourceList);
        var policy = new AIiSdoMergePolicy() {
            @Override public String mergeKeyId(String path) { return "ById"; }
        };
        Assert.expectThrows(AIxSdoMergeKeyConflictException.class,
                () -> target.mergeReferencesFrom(source, policy));
        Assert.assertEquals(target.getId(), "OLD");
        Assert.assertSame(target.getPayload(), indexed);
        Assert.assertEquals(byId.get("node-0"), List.of(nodes.get(0)));
    }

    @Test public void allBeforeCallbacksRunBeforeAnyAssignmentCommit() {
        var target = newNode("OLD");
        var source = newNode("NEW");
        source.setPayload(new AIcBoundedList<Object>());
        List<String> calls = new ArrayList<>();
        AIiChangeListener<AIiSdoChangeEvent> veto = new AIiChangeListener<>() {
            @Override public void beforeChange(AIiSdoChangeEvent event) {
                calls.add("before:" + event.getFieldName() + ":" + target.getId());
                if ("Payload".equals(event.getFieldName()))
                    throw new IllegalArgumentException("payload veto");
            }
            @Override public void afterChange(AIiSdoChangeEvent event) {
                calls.add("after:" + event.getFieldName());
            }
        };
        target.addChangeListener(veto);
        Assert.expectThrows(AIxChangeRejectedException.class,
                () -> target.assignReferencesFrom(source));
        Assert.assertEquals(target.getId(), "OLD");
        Assert.assertFalse(target.isRawFieldPresent("Payload"));
        Assert.assertEquals(calls, List.of("before:Id:OLD", "before:Payload:OLD"));
        target.removeChangeListener(veto);
        calls.clear();
        AIiChangeListener<AIiSdoChangeEvent> observing = new AIiChangeListener<>() {
            @Override public void beforeChange(AIiSdoChangeEvent event) {
                calls.add("before:" + event.getFieldName() + ":" + target.getId());
            }
            @Override public void afterChange(AIiSdoChangeEvent event) {
                calls.add("after:" + event.getFieldName() + ":" + target.getId());
            }
        };
        target.addChangeListener(observing);
        target.assignReferencesFrom(source);
        Assert.assertEquals(calls, List.of("before:Id:OLD", "before:Payload:OLD",
                "after:Id:NEW", "after:Payload:NEW"));
    }

    @Test public void afterFailureStillNotifiesOtherListenersAndFields() {
        var target = newNode("OLD");
        var source = newNode("NEW");
        source.setPayload(new AIcBoundedList<Object>());
        List<String> calls = new ArrayList<>();
        AIiChangeListener<AIiSdoChangeEvent> failing = new AIiChangeListener<>() {
            @Override public void beforeChange(AIiSdoChangeEvent event) { }
            @Override public void afterChange(AIiSdoChangeEvent event) {
                calls.add("fail:" + event.getFieldName());
                throw new IllegalStateException("observer failed");
            }
        };
        AIiChangeListener<AIiSdoChangeEvent> receiving = new AIiChangeListener<>() {
            @Override public void beforeChange(AIiSdoChangeEvent event) { }
            @Override public void afterChange(AIiSdoChangeEvent event) {
                calls.add("ok:" + event.getFieldName());
            }
        };
        target.addChangeListener(failing);
        target.addChangeListener(receiving);
        Assert.expectThrows(AIxChangeNotificationException.class,
                () -> target.assignReferencesFrom(source));
        Assert.assertEquals(target.getId(), "NEW");
        Assert.assertSame(target.getPayload(), source.getPayload());
        Assert.assertEquals(calls, List.of("fail:Id", "ok:Id", "fail:Payload", "ok:Payload"));
    }

    @Test public void cyclicGraphMergeNotifiesBeforeOriginalAndAfterFinalState() {
        var target = AIcSdoComplexChangeGraphFixture.makeGraph();
        var source = AIcSdoComplexChangeGraphFixture.makeGraph();
        source.get(5).setId("UPDATED-FIVE");
        List<String> beforeIds = new ArrayList<>();
        List<String> afterIds = new ArrayList<>();
        AIiChangeListener<AIiSdoChangeEvent> listener = new AIiChangeListener<>() {
            @Override public void beforeChange(AIiSdoChangeEvent event) {
                if (event.getOrigin() == target.get(5) && "Id".equals(event.getFieldName()))
                    beforeIds.add(target.get(5).getId());
            }
            @Override public void afterChange(AIiSdoChangeEvent event) {
                if (event.getOrigin() == target.get(5) && "Id".equals(event.getFieldName()))
                    afterIds.add(target.get(5).getId());
            }
        };
        target.get(0).addChangeListener(listener);
        target.get(0).mergeReferencesFrom(source.get(0), AIiSdoMergePolicy.standard());
        Assert.assertFalse(beforeIds.isEmpty());
        Assert.assertEquals(beforeIds.size(), afterIds.size());
        for (String id : beforeIds) Assert.assertEquals(id, "node-5");
        for (String id : afterIds) Assert.assertEquals(id, "UPDATED-FIVE");
    }

    @Test public void twoIndexedItemsCanSwapUniqueKeysWithinOneMerge() {
        var first = newNode("A");
        var second = newNode("B");
        var indexed = new AIcMultiMappedList<Object>(false,
                List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true)));
        indexed.add(first);
        indexed.add(second);
        var target = newNode("holder");
        target.setPayload(indexed);
        target.setNext(first);
        target.setAlias(second);
        var source = newNode("holder");
        source.setNext(newNode("B"));
        source.setAlias(newNode("A"));
        var byId = indexed.<String>mapByKeyId("ById");
        target.mergeReferencesFrom(source, AIiSdoMergePolicy.standard());
        Assert.assertSame(target.getNext(), first);
        Assert.assertSame(target.getAlias(), second);
        Assert.assertEquals(first.getId(), "B");
        Assert.assertEquals(second.getId(), "A");
        Assert.assertEquals(byId.get("A"), List.of(second));
        Assert.assertEquals(byId.get("B"), List.of(first));
    }


    @Test public void keyedMergeRemovesMissingItems() {
        var locNodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var locTargetList = AIcSdoComplexChangeGraphFixture.makeDualIndexedList(locNodes);
        var locTarget = newNode("holder");
        var locSource = newNode("holder");
        locTarget.setPayload(locTargetList);
        var locIncoming = new AIcMultiMappedList<Object>(false,
                List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true),
                        new AIcSdoResolvedKeyDefinition("ByAliasId", new String[]{"Alias.Id"}, true)));
        locIncoming.add(locNodes.get(0).deepClone());
        locSource.setPayload(locIncoming);
        var locPolicy = new AIiSdoMergePolicy() {
            @Override public String mergeKeyId(String aPath) { return "ById"; }
            @Override public eu.algites.lib.common.object.merging.AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) {
                return eu.algites.lib.common.object.merging.AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING;
            }
        };
        locTarget.mergeReferencesFrom(locSource, locPolicy);
        Assert.assertSame(locTarget.getPayload(), locTargetList);
        Assert.assertEquals(locTargetList.size(), 1);
        Assert.assertFalse(locTargetList.<String>mapByKeyId("ById").containsKey("node-1"));
    }

    @Test public void allNonKeyedStrategiesPreserveOrReplaceListReference() {
        for (var locStrategy : eu.algites.lib.common.object.merging.AIngListMergeStrategy_1.values()) {
            List<String> locExpected = switch (locStrategy) {
                case REPLACE_REFERENCE, ASSIGN_ITEMS, MERGE_BY_INDEX -> List.of("B", "D", "D");
                case APPEND_ALL_ITEMS -> List.of("A", "B", "C", "B", "D", "D");
                case APPEND_DISTINCT_ITEMS -> List.of("A", "B", "C", "D");
                case PREPEND_ALL_ITEMS -> List.of("B", "D", "D", "A", "B", "C");
                case PREPEND_DISTINCT_ITEMS -> List.of("D", "A", "B", "C");
                case PRESERVE_EXISTING_ITEMS, MERGE_MATCHING_ITEMS_ONLY -> List.of("A", "B", "C");
                case REMOVE_MATCHING_ITEMS -> List.of("A", "C");
                case RETAIN_MATCHING_ITEMS -> List.of("B");
                default -> null;
            };
            if (locExpected == null) continue;
            var locCurrent = new AIcBoundedList<Object>();
            locCurrent.addAll(List.of("A", "B", "C"));
            var locIncoming = new AIcBoundedList<Object>();
            locIncoming.addAll(List.of("B", "D", "D"));
            var locTarget = newNode("target");
            var locSource = newNode("source");
            locTarget.setPayload(locCurrent);
            locSource.setPayload(locIncoming);
            locTarget.mergeReferencesFrom(locSource, new AIiSdoMergePolicy() {
                @Override public eu.algites.lib.common.object.merging.AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) {
                    return locStrategy;
                }
            });
            Assert.assertEquals(locTarget.getPayload(), locExpected);
            Assert.assertSame(locTarget.getPayload(), locStrategy.name().equals("REPLACE_REFERENCE") ? locIncoming : locCurrent);
        }
    }

    @Test public void setMergeAndProspectiveMemberCollision() {
        var locOwner = newNode("owner");
        var locSource = newNode("source");
        var locTarget = new eu.algites.lib.common.set.AIcBoundedSet<Object>();
        var locIncoming = new eu.algites.lib.common.set.AIcBoundedSet<Object>();
        locTarget.addAll(List.of("one", "two"));
        locIncoming.addAll(List.of("two", "three"));
        locOwner.setPayload(locTarget);
        locSource.setPayload(locIncoming);
        locOwner.mergeReferencesFrom(locSource, AIiSdoMergePolicy.standard());
        Assert.assertSame(locOwner.getPayload(), locTarget);
        Assert.assertEquals(new ArrayList<>(locTarget), List.of("one", "two", "three"));
        var locFirst = newNode("first");
        var locSecond = newNode("second");
        var locMembers = new eu.algites.lib.common.set.AIcBoundedSet<Object>();
        locMembers.addAll(List.of(locFirst, locSecond));
        locOwner.setPayload(locMembers);
        Assert.expectThrows(AIxChangeRejectedException.class, () -> locSecond.setId("first"));
        Assert.assertEquals(locSecond.getId(), "second");
    }

    private static AIiSdoMergePolicy byIndex() {
        return new AIiSdoMergePolicy() {
            @Override public eu.algites.lib.common.object.merging.AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) {
                return eu.algites.lib.common.object.merging.AIngListMergeStrategy_1.MERGE_BY_INDEX;
            }
        };
    }

    @Test public void graphMergeCollectionCycleAndSharedTargetIdentity() {
        var locTarget = newNode("target");
        var locChild = newNode("old");
        var locSource = newNode("source");
        var locIncoming = newNode("new");
        var locCurrent = new AIcBoundedList<Object>();
        var locSupplied = new AIcBoundedList<Object>();
        locCurrent.addAll(List.of(locChild, locChild));
        locSupplied.addAll(List.of(locIncoming, locIncoming));
        locTarget.setPayload(locCurrent);
        locSource.setPayload(locSupplied);
        locChild.setNext(locTarget);
        locIncoming.setNext(locSource);
        locTarget.setAlias(locChild);
        locSource.setAlias(locIncoming);
        locTarget.mergeReferencesFrom(locSource, byIndex());
        Assert.assertSame(locTarget.getPayload(), locCurrent);
        Assert.assertSame(locCurrent.get(0), locChild);
        Assert.assertSame(locCurrent.get(1), locChild);
        Assert.assertSame(locTarget.getAlias(), locChild);
        Assert.assertSame(locChild.getNext(), locTarget);
        Assert.assertEquals(locChild.getId(), "new");
        Assert.assertSame(locIncoming.getNext(), locSource);
    }

    @Test public void graphMergeCollectionVetoDoesNotMutateAnyNode() {
        var locTarget = newNode("target");
        var locChild = newNode("old");
        var locSource = newNode("source");
        var locIncoming = newNode("new");
        var locCurrent = new AIcBoundedList<Object>();
        var locSupplied = new AIcBoundedList<Object>();
        locCurrent.add(locChild);
        locSupplied.addAll(List.of(locIncoming, newNode("append")));
        locTarget.setPayload(locCurrent);
        locSource.setPayload(locSupplied);
        AIiChangeListener<AIiSdoChangeEvent> locListener = new AIiChangeListener<>() {
            @Override public void beforeChange(AIiSdoChangeEvent aEvent) { throw new IllegalArgumentException("veto child"); }
            @Override public void afterChange(AIiSdoChangeEvent aEvent) { Assert.fail("No commit expected"); }
        };
        locChild.addChangeListener(locListener);
        Assert.expectThrows(AIxChangeRejectedException.class, () -> locTarget.mergeReferencesFrom(locSource, byIndex()));
        Assert.assertEquals(locTarget.getId(), "target");
        Assert.assertEquals(locChild.getId(), "old");
        Assert.assertSame(locTarget.getPayload(), locCurrent);
        Assert.assertEquals(locCurrent.size(), 1);
    }

    @Test public void graphMergeMappedItemsSwapKeysAndKeepIdentity() {
        var locDefinition = List.of(new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true));
        var locCurrent = new AIcMultiMappedList<Object>(false, locDefinition);
        var locSupplied = new AIcMultiMappedList<Object>(false, locDefinition);
        var locA = newNode("A");
        var locB = newNode("B");
        locCurrent.addAll(List.of(locA, locB));
        locSupplied.addAll(List.of(newNode("B"), newNode("A"), newNode("C")));
        var locTarget = newNode("target");
        var locSource = newNode("source");
        locTarget.setPayload(locCurrent);
        locSource.setPayload(locSupplied);
        locTarget.mergeReferencesFrom(locSource, byIndex());
        Assert.assertSame(locCurrent.get(0), locA);
        Assert.assertSame(locCurrent.get(1), locB);
        Assert.assertEquals(locA.getId(), "B");
        Assert.assertEquals(locB.getId(), "A");
        Assert.assertSame(locCurrent.get(2), locSupplied.get(2));
    }

    @Test public void graphMergeRejectsDivergentSourceForSharedTarget() {
        var locTarget = newNode("target");
        var locSource = newNode("source");
        var locShared = newNode("old");
        locTarget.setNext(locShared);
        locTarget.setAlias(locShared);
        locSource.setNext(newNode("one"));
        locSource.setAlias(newNode("two"));
        Assert.expectThrows(AIxSdoMergeSharedTargetConflictException.class, () -> locTarget.mergeReferencesFrom(locSource));
        Assert.assertEquals(locTarget.getId(), "target");
        Assert.assertEquals(locShared.getId(), "old");
    }

    @Test public void afterChangeObserverSeesFinalIndexBeforeAnyItemNotification() {
        var locA = newNode("A");
        var locB = newNode("B");
        var locIndex = new AIcMultiMappedList<Object>(false, List.of(
                new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true)));
        locIndex.addAll(List.of(locA, locB));
        var locTarget = newNode("old");
        var locSource = newNode("new");
        locTarget.setPayload(locIndex);
        locTarget.setNext(locA);
        locTarget.setAlias(locB);
        locSource.setNext(newNode("B"));
        locSource.setAlias(newNode("A"));
        var locView = locIndex.<String>mapByKeyId("ById");
        var locObserved = new ArrayList<List<Object>>();
        AIiChangeListener<AIiSdoChangeEvent> locObserver = new AIiChangeListener<>() {
            @Override public void beforeChange(AIiSdoChangeEvent aEvent) { }
            @Override public void afterChange(AIiSdoChangeEvent aEvent) {
                if (aEvent.getOrigin() == locTarget && aEvent.getFieldName().equals("Id"))
                    locObserved.add(List.of(locView.get("A").get(0), locView.get("B").get(0)));
            }
        };
        locTarget.addChangeListener(locObserver);
        locTarget.mergeReferencesFrom(locSource);
        Assert.assertEquals(locObserved.size(), 1);
        Assert.assertSame(locObserved.get(0).get(0), locB);
        Assert.assertSame(locObserved.get(0).get(1), locA);
    }
}
