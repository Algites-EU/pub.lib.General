package eu.algites.lib.data.smartdataobject.impl.format.xml;


import eu.algites.lib.data.smartdataobject.impl.format.xml.AIsXmlTextFormatProfiles;
import org.testng.annotations.Test;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObject;
import eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import java.io.StringReader;
import javax.xml.parsers.DocumentBuilderFactory;
import org.xml.sax.InputSource;

/** Integration test for XML schema QName rendering and ServiceLoader discovery. */
public final class AItcXmlXsdSdoStringRendererTest {
    @AIaDataObjectXmlSchema(definitionKind=AInXmlObjectDefinitionKind.ELEMENT,
            namespace="urn:case", namespaceLocalName="Case")
    interface Case extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="title")
        @AIaDataObjectFieldXmlSchema(namespace="urn:case", namespaceLocalName="Title")
        String getTitle();
        @AIaDataObjectField(dataFieldName="age")
        @AIaDataObjectFieldXmlSchema(namespace="urn:attributes", namespaceLocalName="age",
                valueKind=AInXmlValueKind.ATTRIBUTE)
        Integer getAge();
        @AIaDataObjectField(dataFieldName="child")
        @AIaDataObjectFieldXmlSchema(namespace="urn:case", namespaceLocalName="Child")
        Case getChild();
    }

    /** Concrete metadata-bearing SDO test fixture for direct XML_XSD rendering. */
    public static class CaseSDO extends AIcTypedSmartDataObject implements Case {
        /** Creates an empty test fixture. */
        public CaseSDO() { }
        /** {@inheritDoc} */
        @Override public String getTitle() { return (String) get_EffectiveField("Title"); }
        /** {@inheritDoc} */
        @Override public Integer getAge() { return (Integer) get_EffectiveField("Age"); }
        /** {@inheritDoc} */
        @Override public Case getChild() { return (Case) get_EffectiveField("Child"); }
        /** Stores the explicitly present title for testing XML rendering. */
        public void setTitle(String title) { set_RawField("Title", title); }
        /** Stores the qualified XML attribute value for rendering tests. */
        public void setAge(Integer age) { set_RawField("Age", age); }
        /** Stores a nested SDO, including a back-reference for cycle tests. */
        public void setChild(Case child) { set_RawField("Child", child); }
    }

    /**
     * Exercises the actual renderer and a namespace-aware JDK XML parser.
     * @throws Exception if parsing fails or any integration assertion fails
     */
    @Test
    public void testRegression() throws Exception {
        if (!AIsCategoryProviderDiscovery.getAvailableProviderIds(AIiSdoStringRendererFactory.class,
                AIsXmlTextFormatProfiles.XML_XSD.getId()).contains("algites-xml-xsd"))
            throw new AssertionError("XML_XSD renderer factory missing from CPDiscovery");
        var root = new CaseSDO();
        root.setTitle( "Příliš <&>");
        root.setAge( 44);
        var child = new CaseSDO();
        child.setTitle( "Brno");
        root.setChild( child);
        var text = root.toString_RawValues(AIsXmlTextFormatProfiles.XML_XSD,
                AInTextOutputObjectReferenceMode.NO_REFERENCES);
        var dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        var doc = dbf.newDocumentBuilder().parse(new InputSource(new StringReader(text)));
        var el = doc.getDocumentElement();
        if (!"urn:case".equals(el.getNamespaceURI()) || !"Case".equals(el.getLocalName())
                || !"44".equals(el.getAttributeNS("urn:attributes", "age"))
                || !"Příliš <&>".equals(el.getElementsByTagNameNS("urn:case", "Title").item(0).getTextContent())
                || el.getElementsByTagNameNS("urn:case", "Child").getLength() != 1)
            throw new AssertionError("XML_XSD QNames or data contents are incorrect: " + text);
        if (root.getRawValues().size() != 3) throw new AssertionError("Renderer modified raw values");
        try {
            root.toString_RawValues(AIsXmlTextFormatProfiles.XML_XSD,
                    AInTextOutputObjectReferenceMode.REPEATED_OBJECTS);
            throw new AssertionError("Unexpected XML_XSD references enabled");
        } catch (IllegalArgumentException expected) { /* Expected unsupported reference mode. */ }
        child.setChild( root);
        try {
            root.toString_RawValues(AIsXmlTextFormatProfiles.XML_XSD,
                    AInTextOutputObjectReferenceMode.NO_REFERENCES);
            throw new AssertionError("Unexpected cyclic XML_XSD graph encoded");
        } catch (IllegalArgumentException expected) { /* Cycles cannot use XSD references. */ }
        System.out.println("OK: schema-bound XML factory, QName and cycle checks");
    }
}
