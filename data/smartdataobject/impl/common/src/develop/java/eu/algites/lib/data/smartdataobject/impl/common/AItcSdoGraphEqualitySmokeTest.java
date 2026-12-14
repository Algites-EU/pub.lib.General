package eu.algites.lib.data.smartdataobject.impl.common;


import org.testng.annotations.Test;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * TestNG regressions for recursive SDO graph equality and hash contracts,
 * including aliases, read-only proxies and unordered map entries.
 */
public final class AItcSdoGraphEqualitySmokeTest {

    /** Read contract with one graph edge and no serialization binding. */
    public interface Node extends AIiDataObject {
        /** @return next node, if assigned */
        @AIaDataObjectField(dataFieldName="next") Node getNext();
    }

    /** Writable, metadata-registered SDO test node. */
    @AIaSmartDataObjectImplementationBinding(readContracts={Node.class})
    public static final class NodeSDO extends AIcTypedSmartDataObject<NodeSDO, NodeSDO.ReadOnlyNode>
            implements Node {
        private final ReadOnlyNode proxy = new ReadOnlyNode(this);
        /** @return cached live read-only view */
        @Override public ReadOnlyNode getReadOnlyProxy() { return proxy; }
        /** {@inheritDoc} */
        @Override public Node getNext() { return (Node) get_EffectiveField("Next"); }
        /** @param aNext new next node in the graph */
        public void setNext(Node aNext) { set_RawField("Next", aNext); }

        /** Single cached read-only view of its containing node. */
        public static final class ReadOnlyNode extends AIcSmartDataObjectProxy<NodeSDO>
                implements Node {
            /** @param aNode source node */
            private ReadOnlyNode(NodeSDO aNode) { super(aNode); }
            /** {@inheritDoc} */
            @Override public Node getNext() { return (Node) getReadOnlyEffectiveField("Next"); }
        }
    }

    /**
     * Checks equality, alias topology, cycle termination and map-order-free hash.
     */
    @Test
    public void testRegression() {
        var a = new NodeSDO();
        var b = new NodeSDO();
        a.setNext(a);
        b.setNext(b);
        require(a.equals(b), "Two separately allocated self-cycles must compare equal");
        require(a.hashCode() == b.hashCode(), "Equal self-cycles must hash equally");
        NodeSDO.ReadOnlyNode proxy = a.getReadOnlyProxy();
        require(a.equals(proxy) && proxy.equals(a) && proxy.equals(b.getReadOnlyProxy()),
                "Proxy and SDO graph equality is not symmetric");
        require(proxy.hashCode() == a.hashCode(), "Proxy hash must equal backing SDO hash");
        var c = new NodeSDO();
        var d = new NodeSDO();
        c.setNext(d);
        d.setNext(c);
        require(!a.equals(c), "A self-loop must not equal a two-node cycle");
        var absent = new NodeSDO();
        require(!absent.equals(a), "Different raw presence states were conflated");
        Map<String, Object> first = new LinkedHashMap<>();
        first.put("left", a);
        first.put("right", a);
        Map<String, Object> second = new LinkedHashMap<>();
        second.put("right", b);
        second.put("left", b);
        require(AIsSmartDataObjectGraphValues.equivalent(first, second),
                "Map iteration order must not affect equality");
        require(AIsSmartDataObjectGraphValues.hash(first) == AIsSmartDataObjectGraphValues.hash(second),
                "Map iteration order must not affect hash");
        var separate = new NodeSDO();
        separate.setNext(separate);
        second.put("right", separate);
        require(!AIsSmartDataObjectGraphValues.equivalent(first, second),
                "Different sharing topology must not compare equal");
        List<Object> cycle1 = new ArrayList<>();
        cycle1.add(cycle1);
        List<Object> cycle2 = new ArrayList<>();
        cycle2.add(cycle2);
        require(AIsSmartDataObjectGraphValues.equivalent(cycle1, cycle2),
                "Self-referential lists must compare without recursion overflow");
        require(AIsSmartDataObjectGraphValues.hash(cycle1) == AIsSmartDataObjectGraphValues.hash(cycle2),
                "Self-referential lists must hash without recursion overflow");
        System.out.println("PASS Java SDO graph equality and cycle-safe hashing");
    }

    /**
     * Checks one condition and emits a precise failure explanation.
     * @param aCondition tested contract
     * @param aMessage explanation if the contract is broken
     */
    private static void require(boolean aCondition, String aMessage) {
        if (!aCondition) throw new AssertionError(aMessage);
    }
}
