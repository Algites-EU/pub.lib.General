package eu.algites.lib.data.smartdataobject.impl.format.json;


import eu.algites.lib.data.smartdataobject.impl.format.json.AIsJsonTextFormatProfiles;
import org.testng.annotations.Test;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;

/**
 * TestNG integration regression for ClassLoader-registered JSON renderers.
 * The generated-style node fixture is shared with graph-identity regressions.
 */
public final class AItcSdoJsonStringRendererTest {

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


    /** Required number with a non-materializing virtual default. */
    interface DefaultNumber extends eu.algites.lib.data.dataobject.AIiDataObject {
        /** @return the effective number supplied by its factory */
        @eu.algites.lib.data.dataobject.AIaDataObjectField(allowsNull = false)
        @eu.algites.lib.data.dataobject.AIaDataObjectFieldDefault(
                kind = eu.algites.lib.data.dataobject.AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                defaultValueFactory = @eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactoryDefinition(
                        factoryInterface = eu.algites.lib.data.dataobject.AIiFieldDefaultScalarValueFactory.class),
                defaultArguments = {"77"})
        Integer getNumber();
    }

    /** Test-only concrete data object with an absent, default-backed field. */
    @eu.algites.lib.data.smartdataobject.impl.common.AIaSmartDataObjectImplementationBinding(readContracts = {DefaultNumber.class})
    public static final class DefaultNumberSDO extends eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject implements DefaultNumber {
        /** Creates an empty object without materializing its default. */
        public DefaultNumberSDO() { }
        /** {@inheritDoc} */
        @Override public Integer getNumber() { return (Integer) get_EffectiveField("Number"); }
    }

    /**
     * Verifies ServiceLoader wiring, self-references and selected text modes.
     */
    @Test
    public void testRegression() {
        var registered = AIsCategoryProviderDiscovery.getAvailableProviderIds(
                AIiSdoStringRendererFactory.class, AIsJsonTextFormatProfiles.JSON_DIAGNOSTIC.getId());
        if (!registered.contains("algites-json")) throw new AssertionError("JSON renderer factory not discovered");
        var node = new NodeSDO();
        node.setNext(node);
        String repeated = node.toString_RawValues(AIsJsonTextFormatProfiles.JSON_DIAGNOSTIC,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
        if (!repeated.contains("\"$id\":\"1\"") || !repeated.contains("\"$ref\":\"1\""))
            throw new AssertionError("Self-cycle was not encoded as a reference: " + repeated);
        if (!node.toString().equals(node.toString_RawValues(
                eu.algites.lib.data.smartdataobject.impl.common.AIsSdoStringRenderingDefaults.BUILTIN_DEFAULT_PROFILE,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS)))
            throw new AssertionError("Default toString must use the format-independent renderer");
        String dotnet = node.toString_RawValues(AIsJsonTextFormatProfiles.JSON_DOTNET_PRESERVE,
                AInTextOutputObjectReferenceMode.ALL_OBJECTS);
        if (!dotnet.contains("\"Next\":{\"$ref\":\"1\"}"))
            throw new AssertionError("Dotnet-compatible reference shape missing: " + dotnet);
        try {
            node.toString_RawValues(AIsJsonTextFormatProfiles.JSON_DIAGNOSTIC,
                    AInTextOutputObjectReferenceMode.NO_REFERENCES);
            throw new AssertionError("Cyclic graph unexpectedly rendered with NO_REFERENCES");
        } catch (IllegalArgumentException expected) { /* Requested policy cannot terminate cycles. */ }
        try {
            node.toString_RawValues(AIsJsonTextFormatProfiles.JSON_STANDARD,
                    AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
            throw new AssertionError("Unsupported JSON standard reference policy unexpectedly accepted");
        } catch (IllegalArgumentException expected) { /* Unsupported modes fail explicitly. */ }
        var scalar = new NodeSDO();
        scalar.setColor(Color.RED);
        String standard = scalar.toString_RawValues(AIsJsonTextFormatProfiles.JSON_STANDARD,
                AInTextOutputObjectReferenceMode.NO_REFERENCES);
        if (!standard.contains("\"Color\":\"r-stable\""))
            throw new AssertionError("Persisted enum value missing from standard JSON: " + standard);
        var defaults = new DefaultNumberSDO();
        String raw = defaults.toString_RawValues(AIsJsonTextFormatProfiles.JSON_STANDARD,
                AInTextOutputObjectReferenceMode.NO_REFERENCES);
        String effective = defaults.toString_EffectiveValues(AIsJsonTextFormatProfiles.JSON_STANDARD,
                AInTextOutputObjectReferenceMode.NO_REFERENCES);
        if (!"{}".equals(raw) || !"{\"Number\":77}".equals(effective)
                || defaults.isRawFieldPresent("Number"))
            throw new AssertionError("Virtual default incorrectly rendered or persisted: " + raw + " vs " + effective);
        System.out.println("OK: CPDiscovery JSON renderer, profiles, modes, cycles, enum codes");
    }
}
