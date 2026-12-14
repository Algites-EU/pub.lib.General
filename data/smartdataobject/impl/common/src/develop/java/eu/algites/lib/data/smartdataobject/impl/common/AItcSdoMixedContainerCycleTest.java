package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.smartdataobject.AInSdoFieldValueLoadingMode;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * TestNG coverage for mixed SDO/container cycles in equality, hashing and text.
 * An identity-backed Set is used because ordinary hash sets cannot reliably
 * insert an object whose hash depends on the not-yet-constructed cyclic graph.
 */
public final class AItcSdoMixedContainerCycleTest {
    /** A read contract whose raw payload may be any supported graph container. */
    public interface PayloadNode extends AIiDataObject {
        /** @return the current payload */
        @AIaDataObjectField(dataFieldName = "payload") Object getPayload();
    }

    /** Minimal writable node with a read-only projection. */
    @AIaSmartDataObjectImplementationBinding(readContracts = {PayloadNode.class})
    public static final class PayloadSdo extends AIcTypedSmartDataObject<PayloadSdo, PayloadSdo.ReadOnlyPayload>
            implements PayloadNode {
        private final ReadOnlyPayload proxy = new ReadOnlyPayload(this);

        /** @return shared read-only view */
        @Override public ReadOnlyPayload getReadOnlyProxy() { return proxy; }
        /** {@inheritDoc} */
        @Override public Object getPayload() { return get_EffectiveField("Payload"); }
        /** @param aPayload raw graph payload */
        public void setPayload(Object aPayload) { set_RawField("Payload", aPayload); }

        /** Read-only counterpart of {@link PayloadSdo}. */
        public static final class ReadOnlyPayload extends AIcSmartDataObjectProxy<PayloadSdo>
                implements PayloadNode {
            /** @param aSource node exposed by this read-only view */
            private ReadOnlyPayload(PayloadSdo aSource) { super(aSource); }
            /** {@inheritDoc} */
            @Override public Object getPayload() { return getReadOnlyEffectiveField("Payload"); }
        }
    }

    /**
     * Constructs SDO → identity Set → List → Map → original SDO, optionally
     * closing the final edge through a distinct node instead of the root.
     * @param aSelf whether the final reference must lead to the root
     * @return a graph built entirely using existing public SDO setters
     */
    private static PayloadSdo graph(boolean aSelf) {
        PayloadSdo root = new PayloadSdo();
        Set<Object> set = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Object> list = new ArrayList<>();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("back", aSelf ? root : new PayloadSdo());
        list.add(map);
        set.add(list);
        root.setPayload(set);
        return root;
    }

    /** Confirms mixed-container cycles, proxy identity and alias-aware inequality. */
    @Test public void mixedContainerCyclesHaveConsistentEqualityAndHash() {
        PayloadSdo first = graph(true);
        PayloadSdo second = graph(true);
        Assert.assertEquals(first, second);
        Assert.assertEquals(first.hashCode(), second.hashCode());
        Assert.assertEquals(first.getReadOnlyProxy(), second);
        Assert.assertEquals(first.getReadOnlyProxy().hashCode(), first.hashCode());
        Assert.assertNotEquals(first, graph(false));
    }

    /** Checks reference modes and verifies recursive container toString is never used. */
    @Test public void diagnosticTextTerminatesAcrossMixedContainerCycle() {
        PayloadSdo root = graph(true);
        var renderer = new AIcDefaultSdoStringRenderer();
        String text = renderer.render(root, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
        Assert.assertTrue(text.startsWith("PayloadSdo#1{Payload=Set{"), text);
        Assert.assertEquals(root.toString(), text);
        Assert.assertTrue(text.contains("List[Map{\"back\"=<ref#1>}]"), text);
        Assert.assertTrue(renderer.render(root, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.ALL_OBJECTS).contains("Set#"));
        Assert.assertTrue(renderer.render(root, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.CYCLIC_REFERENCES_ONLY).contains("<ref#1>"));
        Assert.assertThrows(IllegalArgumentException.class,
                () -> renderer.render(root, AInSdoFieldValueLoadingMode.RAW_VALUES,
                        AInTextOutputObjectReferenceMode.NO_REFERENCES));
    }

    /** Missing fields are omitted by raw and effective virtual mappings alike. */
    @Test public void absentFieldsDoNotAppearInRawDefaultOutput() {
        String output = new AIcDefaultSdoStringRenderer().render(new PayloadSdo(),
                AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.NO_REFERENCES);
        Assert.assertEquals(output, "PayloadSdo{}");
    }
    /** Also verifies Java arrays between SDO and containers, plus shared acyclic aliases. */
    @Test public void arraysAndAcyclicAliasesFollowReferencePolicies() {
        PayloadSdo root = new PayloadSdo();
        Set<Object> set = Collections.newSetFromMap(new IdentityHashMap<>());
        Map<String, Object> closing = new LinkedHashMap<>();
        closing.put("back", root);
        set.add(List.of(closing));
        root.setPayload(new Object[]{set});
        var renderer = new AIcDefaultSdoStringRenderer();
        String cycle = renderer.render(root, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
        Assert.assertTrue(cycle.startsWith("PayloadSdo#1{Payload=Array[Set{"), cycle);
        Assert.assertTrue(cycle.contains("\"back\"=<ref#1>"), cycle);

        PayloadSdo sharedRoot = new PayloadSdo();
        Map<String, Object> shared = new LinkedHashMap<>();
        shared.put("value", "same instance");
        sharedRoot.setPayload(List.of(shared, shared));
        String repeated = renderer.render(sharedRoot, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
        Assert.assertTrue(repeated.contains("Map#1"), repeated);
        Assert.assertTrue(repeated.contains("<ref#1>"), repeated);
        String withoutRefs = renderer.render(sharedRoot, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.NO_REFERENCES);
        Assert.assertTrue(!withoutRefs.contains("<ref#"), withoutRefs);
    }

    /** A container may refer to itself without the cycle reentering the root SDO. */
    @Test public void listOnlyCycleAlsoUsesIdentityReferences() {
        PayloadSdo first = new PayloadSdo();
        List<Object> firstList = new ArrayList<>();
        firstList.add(firstList);
        first.setPayload(firstList);
        PayloadSdo second = new PayloadSdo();
        List<Object> secondList = new ArrayList<>();
        secondList.add(secondList);
        second.setPayload(secondList);
        Assert.assertEquals(first, second);
        Assert.assertEquals(first.hashCode(), second.hashCode());
        var renderer = new AIcDefaultSdoStringRenderer();
        Assert.assertEquals(renderer.render(first, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS),
                "PayloadSdo{Payload=List#1[<ref#1>]}");
        Assert.assertThrows(IllegalArgumentException.class,
                () -> renderer.render(first, AInSdoFieldValueLoadingMode.RAW_VALUES,
                        AInTextOutputObjectReferenceMode.NO_REFERENCES));
    }

}
