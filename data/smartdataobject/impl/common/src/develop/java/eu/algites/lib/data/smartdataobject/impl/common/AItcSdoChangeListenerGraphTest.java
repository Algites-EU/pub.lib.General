package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.object.change.AIiChangeListener;
import eu.algites.lib.data.smartdataobject.AIiSdoChangeEvent;
import java.util.ArrayList;
import java.util.List;
import org.testng.Assert;
import org.testng.annotations.Test;

/** Java parity tests for two-phase SDO change propagation and index maintenance. */
public final class AItcSdoChangeListenerGraphTest {
    private static final class Recorder implements AIiChangeListener<AIiSdoChangeEvent> {
        private final List<List<Object>> before = new ArrayList<>();
        private final List<List<Object>> after = new ArrayList<>();
        private boolean veto;
        @Override public void beforeChange(AIiSdoChangeEvent aEvent) {
            before.add(aEvent.getPath().getSegments());
            if (veto) throw new IllegalArgumentException("veto");
        }
        @Override public void afterChange(AIiSdoChangeEvent aEvent) {
            after.add(aEvent.getPath().getSegments());
        }
    }

    /** Distinct cycle paths must terminate, retain ordering and match both phases. */
    @Test public void complexCyclesNotifyAllFinitePathsAndSupportVeto() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        Recorder recorder = new Recorder();
        nodes.get(0).addChangeListener(recorder);
        nodes.get(5).setId("updated");
        Assert.assertEquals(nodes.get(5).getId(), "updated");
        Assert.assertEquals(recorder.before, recorder.after);
        Assert.assertTrue(recorder.before.size() >= 2);
        Assert.assertTrue(recorder.before.size() < 4000);
        for (var path : recorder.before) Assert.assertEquals(path.get(path.size() - 1), "Id");
        int before = recorder.before.size();
        recorder.veto = true;
        Assert.expectThrows(IllegalArgumentException.class,
                () -> nodes.get(4).setId("rejected"));
        Assert.assertEquals(nodes.get(4).getId(), "node-4");
        Assert.assertEquals(recorder.after.size(), before);
        recorder.veto = false;
        nodes.get(4).setId("accepted");
        Assert.assertEquals(nodes.get(4).getId(), "accepted");
    }

    /** List insertion subscribes children, and removal detaches their subscriptions. */
    @Test public void boundedListPropagatesStructureAndNestedFields() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var payload = new AIcBoundedList<AIcSdoComplexChangeGraphFixture.Node>();
        nodes.get(0).setPayload(payload);
        Recorder recorder = new Recorder();
        nodes.get(0).addChangeListener(recorder);
        payload.add(nodes.get(1));
        nodes.get(1).setId("changed");
        Assert.assertTrue(recorder.before.contains(List.of("Payload", 0, "Id")));
        Assert.assertTrue(recorder.before.contains(List.of("Payload")));
        payload.clear();
        int oldSize = recorder.before.size();
        nodes.get(1).setId("second-change");
        Assert.assertFalse(recorder.before.subList(oldSize, recorder.before.size())
                .contains(List.of("Payload", 0, "Id")));
    }

    /** Both the direct and the nested schema key must stay valid across writes. */
    @Test public void multipleUniqueIndexesAndExistingMapViewsStayConsistent() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var list = AIcSdoComplexChangeGraphFixture.makeDualIndexedList(nodes);
        var owner = new AIcSdoComplexChangeGraphFixture.Node();
        owner.setPayload(list);
        var byId = list.<String>mapByKeyId("ById");
        var byAlias = list.<String>mapByKeyId("ByAliasId");
        var alias0 = (AIcSdoComplexChangeGraphFixture.Node) nodes.get(0).getAlias();
        var alias1 = (AIcSdoComplexChangeGraphFixture.Node) nodes.get(1).getAlias();
        String oldAlias = alias0.getId();
        alias0.setId("new-alias");
        Assert.assertEquals(byAlias.get("new-alias"), List.of(nodes.get(0)));
        Assert.assertFalse(byAlias.containsKey(oldAlias));
        Assert.expectThrows(IllegalArgumentException.class, () -> alias0.setId(alias1.getId()));
        Assert.assertEquals(alias0.getId(), "new-alias");
        Assert.expectThrows(IllegalArgumentException.class,
                () -> nodes.get(0).setId(nodes.get(1).getId()));
        Assert.assertEquals(byId.get("node-0"), List.of(nodes.get(0)));
        nodes.get(0).setId("new-direct-id");
        Assert.assertEquals(byId.get("new-direct-id"), List.of(nodes.get(0)));
        Assert.assertFalse(byId.containsKey("node-0"));
    }

    /** Cross-node mutations inside a listener must not escape the before phase. */
    @Test public void listenerCannotMutateDifferentSdoDuringBeforeChange() {
        var nodes = AIcSdoComplexChangeGraphFixture.makeGraph();
        var listener = new AIiChangeListener<AIiSdoChangeEvent>() {
            @Override public void beforeChange(AIiSdoChangeEvent event) {
                nodes.get(1).setId("interleaved");
            }
            @Override public void afterChange(AIiSdoChangeEvent event) { }
        };
        nodes.get(0).addChangeListener(listener);
        Assert.expectThrows(IllegalStateException.class,
                () -> nodes.get(0).setId("rejected"));
        Assert.assertEquals(nodes.get(0).getId(), "node-0");
        Assert.assertEquals(nodes.get(1).getId(), "node-1");
        nodes.get(0).removeChangeListener(listener);
        nodes.get(0).setId("accepted");
    }

    /** The same complex graph fixture is usable by equality and clone tests. */
    @Test public void complexFixtureWorksWithEqualityHashAndDeepClone() {
        var first = AIcSdoComplexChangeGraphFixture.makeGraph();
        var second = AIcSdoComplexChangeGraphFixture.makeGraph();
        Assert.assertEquals(first.get(0), second.get(0));
        Assert.assertEquals(first.get(0).hashCode(), second.get(0).hashCode());
        var clone = (AIcSdoComplexChangeGraphFixture.Node) first.get(0).deepClone();
        Assert.assertEquals(clone, first.get(0));
        Assert.assertNotSame(clone, first.get(0));
        ((AIcSdoComplexChangeGraphFixture.Node) clone.getNext()).setId("clone-only");
        Assert.assertEquals(first.get(1).getId(), "node-1");
        Assert.assertNotEquals(clone, first.get(0));
    }
}
