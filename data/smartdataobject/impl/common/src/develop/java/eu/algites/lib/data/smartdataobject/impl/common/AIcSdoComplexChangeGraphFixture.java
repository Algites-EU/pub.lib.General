package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcMultiMappedList;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable, heavily cyclic multi-parent graph for equality, hashing, cloning,
 * and change propagation. Matches the Python test fixture's topology.
 */
public final class AIcSdoComplexChangeGraphFixture {
    private AIcSdoComplexChangeGraphFixture() { }

    /** Read contract with direct, nested and arbitrary payload fields. */
    public interface GraphNode extends AIiDataObject {
        /** @return identifier */
        @AIaDataObjectField(dataFieldName = "id") String getId();
        /** @return next cycle node */
        @AIaDataObjectField(dataFieldName = "next") GraphNode getNext();
        /** @return additional shared/cyclic reference */
        @AIaDataObjectField(dataFieldName = "alias") GraphNode getAlias();
        /** @return optional generic graph payload */
        @AIaDataObjectField(dataFieldName = "payload") Object getPayload();
    }

    /** Mutable node; conventional generated-style proxy and semantic getters. */
    @AIaSmartDataObjectImplementationBinding(readContracts = {GraphNode.class})
    public static final class Node extends AIcTypedSmartDataObject<Node, Node.ReadOnly> implements GraphNode {
        private final ReadOnly proxy = new ReadOnly(this);
        /** {@inheritDoc} */
        @Override public ReadOnly getReadOnlyProxy() { return proxy; }
        /** {@inheritDoc} */
        @Override public String getId() { return (String) get_EffectiveField("Id"); }
        /** @param aValue new ID */
        public void setId(String aValue) { set_RawField("Id", aValue); }
        /** {@inheritDoc} */
        @Override public GraphNode getNext() { return (GraphNode) get_EffectiveField("Next"); }
        /** @param aValue next cycle node */
        public void setNext(GraphNode aValue) { set_RawField("Next", aValue); }
        /** {@inheritDoc} */
        @Override public GraphNode getAlias() { return (GraphNode) get_EffectiveField("Alias"); }
        /** @param aValue additional reference */
        public void setAlias(GraphNode aValue) { set_RawField("Alias", aValue); }
        /** {@inheritDoc} */
        @Override public Object getPayload() { return get_EffectiveField("Payload"); }
        /** @param aValue arbitrary supported value */
        public void setPayload(Object aValue) { set_RawField("Payload", aValue); }

        /** Proxy without exposing mutable setters. */
        public static final class ReadOnly extends AIcSmartDataObjectProxy<Node> implements GraphNode {
            private ReadOnly(Node aNode) { super(aNode); }
            /** {@inheritDoc} */
            @Override public String getId() { return (String) getReadOnlyEffectiveField("Id"); }
            /** {@inheritDoc} */
            @Override public GraphNode getNext() { return (GraphNode) getReadOnlyEffectiveField("Next"); }
            /** {@inheritDoc} */
            @Override public GraphNode getAlias() { return (GraphNode) getReadOnlyEffectiveField("Alias"); }
            /** {@inheritDoc} */
            @Override public Object getPayload() { return getReadOnlyEffectiveField("Payload"); }
        }
    }

    /** @return 7 nodes with distinct IDs, forward and three-step cyclic edges */
    public static List<Node> makeGraph() {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i < 7; i++) nodes.add(new Node());
        for (int i = 0; i < 7; i++) nodes.get(i).setId("node-" + i);
        for (int i = 0; i < 7; i++) {
            nodes.get(i).setNext(nodes.get((i + 1) % 7));
            nodes.get(i).setAlias(nodes.get((i + 3) % 7));
        }
        return nodes;
    }

    /** @return two-node list with two different unique indexes, one nested */
    public static AIcMultiMappedList<Object> makeDualIndexedList(List<Node> aNodes) {
        var list = new AIcMultiMappedList<Object>(false, List.of(
                new AIcSdoResolvedKeyDefinition("ById", new String[]{"Id"}, true),
                new AIcSdoResolvedKeyDefinition("ByAliasId", new String[]{"Alias.Id"}, true)));
        list.add(aNodes.get(0));
        list.add(aNodes.get(1));
        return list;
    }
}
