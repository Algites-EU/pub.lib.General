package eu.algites.lib.data.smartdataobject.impl.format.xml;


import eu.algites.lib.data.smartdataobject.impl.format.xml.AIsXmlTextFormatProfiles;
import org.testng.annotations.Test;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import java.io.StringReader;

/**
 * Tests the actual Java ServiceLoader XML diagnostic renderer using a namespace-
 * aware JDK XML parser, including self-cycles and the unsupported XSD dialect.
 */
public final class AItcSdoXmlStringRendererTest {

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
     * Validates the XML diagnostic graph format through an independent XML parser.
     * @throws Exception if XML parsing or the renderer contract fails
     */
    @Test
    public void testRegression() throws Exception {
        if (!AIsCategoryProviderDiscovery.getAvailableProviderIds(AIiSdoStringRendererFactory.class,
                AIsXmlTextFormatProfiles.XML_DIAGNOSTIC.getId()).contains("algites-xml-diagnostic"))
            throw new AssertionError("XML diagnostic factory not discovered");
        if (AIsCategoryProviderDiscovery.getAvailableProviderIds(AIiSdoStringRendererFactory.class,
                AIsXmlTextFormatProfiles.XML_XSD.getId()).contains("algites-xml-diagnostic"))
            throw new AssertionError("Common XML diagnostic factory must not claim XSD rendering");
        var node = new NodeSDO();
        node.setNext(node);
        String text = node.toString_RawValues(AIsXmlTextFormatProfiles.XML_DIAGNOSTIC,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
        var factory = DocumentBuilderFactory.newDefaultInstance();
        factory.setNamespaceAware(true);
        var xml = factory.newDocumentBuilder().parse(new InputSource(new StringReader(text)));
        String namespace = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/diagnostics_1.xsd";
        if (!namespace.equals(xml.getDocumentElement().getNamespaceURI()))
            throw new AssertionError("Incorrect diagnostic namespace");
        NodeList objects = xml.getElementsByTagNameNS(namespace, "object");
        NodeList refs = xml.getElementsByTagNameNS(namespace, "ref");
        if (objects.getLength() != 1 || refs.getLength() != 1
                || !"id1".equals(((Element) objects.item(0)).getAttribute("id"))
                || !"id1".equals(((Element) refs.item(0)).getAttribute("target")))
            throw new AssertionError("Cyclic XML references were not represented: " + text);
        try {
            node.toString_RawValues(AIsXmlTextFormatProfiles.XML_DIAGNOSTIC,
                    AInTextOutputObjectReferenceMode.NO_REFERENCES);
            throw new AssertionError("Cycle unexpectedly allowed without references");
        } catch (IllegalArgumentException expected) { /* NO_REFERENCES rejects cycles. */ }
        System.out.println("OK: CPDiscovery XML diagnostic renderer, namespace, cycle, XSD separation");
    }
}
