package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIcMultiMappedList;
import eu.algites.lib.data.smartdataobject.AIiSdoMergePolicy;
import eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent;
import eu.algites.lib.data.smartdataobject.AIxSdoMergeConflictException;
import eu.algites.lib.common.object.change.AIiChangeListener;
import eu.algites.lib.common.object.change.AIxChangeRejectedException;
import eu.algites.lib.common.object.change.AIxChangeNotificationException;
import java.util.ArrayList;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Regression tests for raw assignment, proxy sources and cyclic merge. */
public final class AItcSdoAssignmentMergeTest {
    private static AIcSdoComplexChangeGraphFixture.Node newNode(String id) {
        var result = new AIcSdoComplexChangeGraphFixture.Node();
        result.setId(id);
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
        Assert.expectThrows(AIxSdoMergeConflictException.class,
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
        Assert.expectThrows(IllegalArgumentException.class,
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
        Assert.expectThrows(AIxSdoMergeConflictException.class,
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

}
