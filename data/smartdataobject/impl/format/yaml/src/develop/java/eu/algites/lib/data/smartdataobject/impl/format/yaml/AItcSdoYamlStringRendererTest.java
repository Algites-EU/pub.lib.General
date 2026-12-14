package eu.algites.lib.data.smartdataobject.impl.format.yaml;


import eu.algites.lib.data.smartdataobject.impl.format.yaml.AIsYamlTextFormatProfiles;
import org.testng.annotations.Test;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;

/**
 * Integration checks for YAML renderer registration, native aliases, no-reference
 * cycles, explicit field state and enum persistence. These tests exercise actual
 * ServiceLoader discovery rather than constructing renderers directly.
 */
public final class AItcSdoYamlStringRendererTest {

    /** Stable external codes for renderer regression tests. */
    enum Color implements eu.algites.lib.common.enums.AIiEnumItem<String> {
        RED("r-stable");
        private final String code;
        Color(String code) { this.code = code; }
        /** {@inheritDoc} */
        @Override public String code() { return code; }
    }

    /** Read-only contract for the recursive graph fixture. */
    interface Node extends eu.algites.lib.data.dataobject.AIiDataObject {
        /** @return the recursive child */
        @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName="next") Node getNext();
        /** @return the persisted enum */
        @eu.algites.lib.data.dataobject.AIaDataObjectField(dataFieldName="color") Color getColor();
    }

    /** Test-only mutable implementation for renderer assertions. */
    @eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts={Node.class})
    public static final class NodeSDO extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject implements Node {
        /** Creates an empty mutable graph node. */
        public NodeSDO() { }
        /** {@inheritDoc} */
        @Override public Node getNext() { return (Node) get_EffectiveField("Next"); }
        /** {@inheritDoc} */
        @Override public Color getColor() { return (Color) get_EffectiveField("Color"); }
        /** @param next next node */
        public void setNext(Node next) { set_RawField("Next",next); }
        /** @param color color code */
        public void setColor(Color color) { set_RawField("Color",color); }
    }


    /**
     * Tests the built-in YAML renderer under three profile identifiers.
     */
    @Test
    public void testRegression() {
        if (!AIsCategoryProviderDiscovery.getAvailableProviderIds(AIiSdoStringRendererFactory.class,
                AIsYamlTextFormatProfiles.YAML_DIAGNOSTIC.getId()).contains("algites-yaml"))
            throw new AssertionError("YAML factory missing from ServiceLoader");
        var node = new NodeSDO();
        node.setNext(node);
        String graph = node.toString_RawValues(AIsYamlTextFormatProfiles.YAML_NATIVE_REFERENCES,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
        if (!graph.contains("&id1 ") || !graph.contains("*id1"))
            throw new AssertionError("Missing YAML anchors/aliases: " + graph);
        if (graph.contains("$ref")) throw new AssertionError("JSON references leaked into YAML: " + graph);
        String diagnostics = node.toString_RawValues(AIsYamlTextFormatProfiles.YAML_DIAGNOSTIC,
                AInTextOutputObjectReferenceMode.CYCLIC_REFERENCES_ONLY);
        if (!diagnostics.contains("\"$fields\"") || !diagnostics.contains("*id1"))
            throw new AssertionError("Diagnostic YAML cycle missing: " + diagnostics);
        try {
            node.toString_RawValues(AIsYamlTextFormatProfiles.YAML_NATIVE_REFERENCES,
                    AInTextOutputObjectReferenceMode.NO_REFERENCES);
            throw new AssertionError("NO_REFERENCES accepted a cyclic graph");
        } catch (IllegalArgumentException expected) { /* Cyclic graphs need anchors. */ }
        try {
            node.toString_RawValues(AIsYamlTextFormatProfiles.YAML_STANDARD,
                    AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
            throw new AssertionError("Unsupported profile reference mode accepted");
        } catch (IllegalArgumentException expected) { /* Standard YAML profile disallows references. */ }
        var scalar = new NodeSDO();
        scalar.setColor(Color.RED);
        String standard = scalar.toString_RawValues(AIsYamlTextFormatProfiles.YAML_STANDARD,
                AInTextOutputObjectReferenceMode.NO_REFERENCES);
        if (!standard.contains("\"Color\": \"r-stable\""))
            throw new AssertionError("Persisted enum code missing from YAML: " + standard);
        System.out.println("OK: CPDiscovery YAML renderer, aliases, modes, enum codes");
    }
}
