package eu.algites.lib.data.smartdataobject.impl.format.xml;


import eu.algites.lib.data.smartdataobject.impl.format.xml.AIsXmlTextFormatProfiles;
import org.testng.annotations.Test;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AInXmlObjectDefinitionKind;
import eu.algites.lib.data.smartdataobject.AInSdoFieldValueLoadingMode;
import eu.algites.lib.data.smartdataobject.impl.common.AIcSmartDataObject;
import eu.algites.lib.data.smartdataobject.impl.common.AIcTypedSmartDataObject;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

/** Verifies declared getter order and inherited XML ELEMENT/TYPE polymorphism. */
public final class AItcXmlXsdOrderAndPolymorphismTest {
    @AIaDataObjectXmlSchema(definitionKind = AInXmlObjectDefinitionKind.ELEMENT,
            namespace = "urn:order", namespaceLocalName = "Ordered")
    interface Ordered extends AIiDataObject {
        @AIaDataObjectField(dataFieldName = "zulu") String getZulu();
        @AIaDataObjectField(dataFieldName = "beta", order = 2) String getBeta();
        @AIaDataObjectField(dataFieldName = "gamma", order = 0) String getGamma();
        @AIaDataObjectField(dataFieldName = "alpha") String getAlpha();
        @AIaDataObjectField(dataFieldName = "delta", order = 1) String getDelta();
    }

    /** Independent test SDO for the mixed annotated/unannotated getter order. */
    public static final class OrderedSdo extends AIcTypedSmartDataObject implements Ordered {
        /** Creates an initially empty SDO. */
        public OrderedSdo() { }
        /** Sets an explicitly present test field without exposing the protected storage API. */
        public void put(String semantic, Object value) { set_RawField(semantic, value); }
        /** {@inheritDoc} */ @Override public String getZulu() { return (String) get_EffectiveField("Zulu"); }
        /** {@inheritDoc} */ @Override public String getBeta() { return (String) get_EffectiveField("Beta"); }
        /** {@inheritDoc} */ @Override public String getGamma() { return (String) get_EffectiveField("Gamma"); }
        /** {@inheritDoc} */ @Override public String getAlpha() { return (String) get_EffectiveField("Alpha"); }
        /** {@inheritDoc} */ @Override public String getDelta() { return (String) get_EffectiveField("Delta"); }
    }

    @AIaDataObjectXmlSchema(definitionKind = AInXmlObjectDefinitionKind.ELEMENT,
            namespace = "urn:animals", namespaceLocalName = "Animal")
    interface Animal extends AIiDataObject {
        @AIaDataObjectField(dataFieldName = "name", order = 8) String getName();
    }

    @AIaDataObjectXmlSchema(definitionKind = AInXmlObjectDefinitionKind.ELEMENT,
            namespace = "urn:animals", namespaceLocalName = "Dog")
    interface Dog extends Animal {
        @AIaDataObjectField(dataFieldName = "breed", order = 0) String getBreed();
    }

    /** Child ELEMENT implementation with inherited Animal read contract. */
    public static final class DogSdo extends AIcTypedSmartDataObject implements Dog {
        /** Creates a dog with no raw values. */
        public DogSdo() { }
        /** Sets an explicitly present test field without exposing the protected storage API. */
        public void put(String semantic, Object value) { set_RawField(semantic, value); }
        /** {@inheritDoc} */ @Override public String getName() { return (String) get_EffectiveField("Name"); }
        /** {@inheritDoc} */ @Override public String getBreed() { return (String) get_EffectiveField("Breed"); }
    }

    @AIaDataObjectXmlSchema(namespace = "urn:types", namespaceLocalName = "BaseType")
    interface BaseType extends AIiDataObject {
        @AIaDataObjectField(dataFieldName = "name", order = 8) String getName();
    }

    @AIaDataObjectXmlSchema(namespace = "urn:types", namespaceLocalName = "DerivedType")
    interface DerivedType extends BaseType {
        @AIaDataObjectField(dataFieldName = "extra", order = 0) String getExtra();
    }

    /** Child TYPE implementation with inherited BaseType read contract. */
    public static final class DerivedSdo extends AIcTypedSmartDataObject implements DerivedType {
        /** Creates an initially empty derived type. */
        public DerivedSdo() { }
        /** Sets an explicitly present test field without exposing the protected storage API. */
        public void put(String semantic, Object value) { set_RawField(semantic, value); }
        /** {@inheritDoc} */ @Override public String getName() { return (String) get_EffectiveField("Name"); }
        /** {@inheritDoc} */ @Override public String getExtra() { return (String) get_EffectiveField("Extra"); }
    }

    @AIaDataObjectXmlSchema(definitionKind = AInXmlObjectDefinitionKind.ELEMENT,
            namespace = "urn:container", namespaceLocalName = "Container")
    interface Container extends AIiDataObject {
        @AIaDataObjectField(dataFieldName = "pet") Animal getPet();
        @AIaDataObjectField(dataFieldName = "detail")
        @AIaDataObjectFieldXmlSchema(namespace = "urn:container", namespaceLocalName = "Detail")
        BaseType getDetail();
    }

    /** Parent ELEMENT with one substitution-group and one polymorphic TYPE field. */
    public static final class ContainerSdo extends AIcTypedSmartDataObject implements Container {
        /** Creates an empty container. */
        public ContainerSdo() { }
        /** Sets an explicitly present test field without exposing the protected storage API. */
        public void put(String semantic, Object value) { set_RawField(semantic, value); }
        /** {@inheritDoc} */ @Override public Animal getPet() { return (Animal) get_EffectiveField("Pet"); }
        /** {@inheritDoc} */ @Override public BaseType getDetail() { return (BaseType) get_EffectiveField("Detail"); }
    }

    private static Element parse(String text) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(text))).getDocumentElement();
    }

    /**
     * Tests the two supported inheritance patterns and genuine interface declaration order.
     * @throws Exception if the XML parser fails
     */
    @Test
    public void testRegression() throws Exception {
        AIcXmlXsdSdoStringRenderer renderer =
                new AIcXmlXsdSdoStringRenderer(AIsXmlTextFormatProfiles.XML_XSD);
        var ordered = new OrderedSdo();
        for (String semantic : new String[] {"Zulu", "Beta", "Gamma", "Alpha", "Delta"})
            ordered.put(semantic, semantic);
        Element document = parse(renderer.render(ordered, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.NO_REFERENCES));
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < document.getChildNodes().getLength(); i++)
            names.append(document.getChildNodes().item(i).getLocalName()).append(',');
        if (!"gamma,delta,beta,zulu,alpha,".contentEquals(names))
            throw new AssertionError("Unordered fallback did not preserve interface source order: " + names);

        var dog = new DogSdo();
        dog.put("Name", "Karel");
        dog.put("Breed", "Terrier");
        var detail = new DerivedSdo();
        detail.put("Name", "N");
        detail.put("Extra", "E");
        var container = new ContainerSdo();
        container.put("Pet", dog);
        container.put("Detail", detail);
        Element root = parse(renderer.render(container, AInSdoFieldValueLoadingMode.RAW_VALUES,
                AInTextOutputObjectReferenceMode.NO_REFERENCES));
        Element pet = (Element) root.getFirstChild();
        Element typed = (Element) root.getLastChild();
        if (!"Dog".equals(pet.getLocalName()) || !"urn:animals".equals(pet.getNamespaceURI())
                || !"Detail".equals(typed.getLocalName()) || !"urn:container".equals(typed.getNamespaceURI()))
            throw new AssertionError("Inherited ELEMENT substitution changed the wrong QName");
        org.testng.Assert.assertEquals(pet.getFirstChild().getLocalName(), "name");
        org.testng.Assert.assertEquals(typed.getFirstChild().getLocalName(), "name");
        String type = typed.getAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "type");
        if (!type.endsWith(":DerivedType") || !"urn:types".equals(
                typed.lookupNamespaceURI(type.substring(0, type.indexOf(':')))))
            throw new AssertionError("Derived TYPE must have a namespace-qualified xsi:type: " + type);
        try {
            renderer.render(detail, AInSdoFieldValueLoadingMode.RAW_VALUES,
                    AInTextOutputObjectReferenceMode.NO_REFERENCES);
            throw new AssertionError("An XSD TYPE is not a global XML element");
        } catch (IllegalArgumentException expected) {
            if (!expected.getMessage().contains("ELEMENT declaration")) throw expected;
        }
        System.out.println("OK: interface order, ELEMENT substitution and TYPE xsi:type");
    }
}
