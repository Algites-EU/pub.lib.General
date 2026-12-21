package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.data.smartdataobject.impl.common.*;
import eu.algites.lib.common.scalar.AIiVariantScalar;
import eu.algites.lib.data.dataobject.AIiDataObject;
import eu.algites.lib.data.dataobject.AIiVariantDataObject;
import eu.algites.lib.data.dataobject.AIiVariantValue;
import eu.algites.lib.data.dataobject.AIaDataObjectField;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectFieldXmlSchema;
import eu.algites.lib.data.dataobject.xmldefs.AIaDataObjectXmlSchema;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;
import org.testng.Assert;
import org.testng.annotations.Test;

public class AItcVariantRoundtripTest {
    @Test public void testOpenVariantRoundtrip() throws Exception {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
        var locRoot = new AIcVariantSmartDataObject();
        var locDecimal = new BigDecimal("1.12345678901234567890");
        var locInteger = new BigInteger("9223372036854775808123");
        locRoot.setField("values", Arrays.asList(1, "1", true, null, locDecimal, locInteger));
        locRoot.setField("nullable", null);
        var locProvider = new AIcXmlFormatBindingProvider();
        var locText = locProvider.createMarshaller().marshal(locRoot, locRegistry);
        Assert.assertFalse(locText.contains("kind="));
        var locFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        locFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        locFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        try (var locXsd = getClass().getResourceAsStream("variant-value_1.xsd")) {
            Assert.assertNotNull(locXsd);
            locFactory.newSchema(new StreamSource(locXsd)).newValidator().validate(new StreamSource(new StringReader(locText)));
        }
        var locDecoded = locProvider.createUnmarshaller().unmarshalVariant(locText, null, locRegistry);
        var locValues = (java.util.List<?>) locDecoded.getRawValue("values");
        Assert.assertEquals(locValues.size(), 6);
        Assert.assertTrue(locValues.get(0) instanceof Number);
        Assert.assertEquals(locValues.get(0).toString(), "1");
        Assert.assertEquals(locValues.get(1), "1");
        Assert.assertEquals(locValues.get(2), Boolean.TRUE);
        Assert.assertNull(locValues.get(3));
        Assert.assertEquals(locValues.get(4), locDecimal);
        Assert.assertEquals(locValues.get(5), locInteger);
        Assert.assertTrue(locDecoded.isRawFieldPresent("nullable"));
        Assert.assertNull(locDecoded.getRawValue("nullable"));
        Assert.assertFalse(locDecoded.isRawFieldPresent("missing"));
    }

    @Test public void testVariantQNamesAndLexicalForms() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
        var locUnmarshaller = new AIcXmlFormatBindingProvider().createUnmarshaller();
        var locDecoded = locUnmarshaller.unmarshalVariant("""
                <v:variant xmlns:v="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd"
                    xmlns:i="http://www.w3.org/2001/XMLSchema-instance"
                    xmlns:t="http://www.w3.org/2001/XMLSchema" i:type="v:VariantObject">
                  <v:field name="arbitrary key /"><v:value i:type="t:string">  1  </v:value></v:field>
                  <v:field name="array"><v:value i:type="v:VariantArray">
                    <v:item i:type="t:boolean">1</v:item>
                    <v:item i:type="t:integer"> +007 </v:item>
                    <v:item i:type="t:decimal">.25</v:item>
                    <v:item i:nil="1"/>
                    <v:item xmlns:t="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd" i:type="t:VariantObject"/>
                  </v:value></v:field>
                  <v:field name="default QName"><v:value xmlns="http://www.w3.org/2001/XMLSchema" i:type="string">false</v:value></v:field>
                </v:variant>""", null, locRegistry);
        Assert.assertEquals(locDecoded.getRawValue("arbitrary key /"), "  1  ");
        Assert.assertEquals(locDecoded.getRawValue("default QName"), "false");
        var locArray = (java.util.List<?>) locDecoded.getRawValue("array");
        Assert.assertEquals(locArray.get(0), Boolean.TRUE);
        Assert.assertEquals(locArray.get(1).toString(), "7");
        Assert.assertEquals(locArray.get(2), new BigDecimal(".25"));
        Assert.assertNull(locArray.get(3));
        Assert.assertTrue(((eu.algites.lib.data.dataobject.AIiVariantDataObject) locArray.get(4)).getFieldNames().isEmpty());
    }

    @Test public void testInvalidVariantXml() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().build();
        var locUnmarshaller = new AIcXmlFormatBindingProvider().createUnmarshaller();
        for (String locFragment : java.util.List.of(
                "<v:value i:type='bad:string'>text</v:value>",
                "<v:value xmlns:t='urn:foreign' i:type='t:string'>text</v:value>",
                "<v:value i:type='s:decimal'>1e2</v:value>",
                "<v:value i:type='s:integer'>1_2</v:value>",
                "<v:value i:nil='true'>not empty</v:value>",
                "<v:value i:type='s:boolean'>yes</v:value>",
                "<v:value v:kind='string'>old encoding</v:value>")) {
            String locText = "<v:variant xmlns:v='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd' xmlns:i='http://www.w3.org/2001/XMLSchema-instance'"
                    + " xmlns:s='http://www.w3.org/2001/XMLSchema'><v:field name='bad'>"
                    + locFragment + "</v:field></v:variant>";
            Assert.expectThrows(IllegalArgumentException.class, () -> locUnmarshaller.unmarshalVariant(locText, null, locRegistry));
        }
    }

    @AIaDataObjectXmlSchema(namespaceLocalName="VariantFields")
    public interface AIiVariantFields extends AIiDataObject {
        @AIaDataObjectFieldXmlSchema(namespaceLocalName="Scalar")
        @AIaDataObjectField(dataFieldName="Scalar")
        AIiVariantScalar getScalar();
        @AIaDataObjectFieldXmlSchema(namespaceLocalName="Value")
        @AIaDataObjectField(dataFieldName="Value")
        AIiVariantValue getValue();
        @AIaDataObjectFieldXmlSchema(namespaceLocalName="Object")
        @AIaDataObjectField(dataFieldName="Object")
        AIiVariantDataObject getObject();
    }

    @AIaSmartDataObjectImplementationBinding(readContracts={AIiVariantFields.class})
    public static final class AIcVariantFields extends AIcTypedSmartDataObject<AIcVariantFields, AIcVariantFieldsProxy>
            implements AIiVariantFields {
        private final AIcVariantFieldsProxy proxy = new AIcVariantFieldsProxy(this);
        @Override public AIcVariantFieldsProxy getReadOnlyProxy() { return proxy; }
        public AIiVariantScalar getScalar() { return (AIiVariantScalar) get_RawField("Scalar"); }
        public AIiVariantValue getValue() { return (AIiVariantValue) get_RawField("Value"); }
        public AIiVariantDataObject getObject() { return (AIiVariantDataObject) get_RawField("Object"); }
    }

    public static final class AIcVariantFieldsProxy extends AIcSmartDataObjectProxy<AIcVariantFields>
            implements AIiVariantFields {
        AIcVariantFieldsProxy(AIcVariantFields aSource) { super(aSource); }
        public AIiVariantScalar getScalar() { return (AIiVariantScalar) getReadOnlyRawField("Scalar"); }
        public AIiVariantValue getValue() { return (AIiVariantValue) getReadOnlyRawField("Value"); }
        public AIiVariantDataObject getObject() { return (AIiVariantDataObject) getReadOnlyRawField("Object"); }
    }

    @Test public void testDeclaredVariantFieldsRoundtrip() throws Exception {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(AIcVariantFields.class).build();
        var locProvider = new AIcXmlFormatBindingProvider();
        var locReader = locProvider.createUnmarshaller();
        var locObject = (AIcVariantFields) locReader.unmarshal("""
                <VariantFields xmlns:v="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd"
                   xmlns:i="http://www.w3.org/2001/XMLSchema-instance" xmlns:s="http://www.w3.org/2001/XMLSchema">
                  <Scalar i:type="s:boolean">false</Scalar>
                  <Value i:type="v:VariantArray"><v:item i:type="s:integer">7</v:item></Value>
                  <Object><v:field name="key"><v:value i:type="s:string">7</v:value></v:field></Object>
                </VariantFields>""", AIiVariantFields.class, locRegistry);
        Assert.assertEquals(locObject.getScalar().toWireValue(), Boolean.FALSE);
        Assert.assertTrue(locObject.getValue() instanceof AIiVariantValue.ListValue);
        Assert.assertEquals(locObject.getObject().getRawValue("key"), "7");
        String locText = locProvider.createMarshaller().marshal(locObject, locRegistry);
        var locFactory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
        locFactory.setNamespaceAware(true);
        var locDocument = locFactory.newDocumentBuilder().parse(new org.xml.sax.InputSource(new StringReader(locText)));
        var locElement = (org.w3c.dom.Element) locDocument.getElementsByTagName("Object").item(0);
        Assert.assertFalse(locElement.hasAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "type"));
        var locDecoded = (AIcVariantFields) locReader.unmarshal(locText, AIiVariantFields.class, locRegistry);
        Assert.assertEquals(locDecoded.getScalar().toWireValue(), Boolean.FALSE);
        var locValue = (AIiVariantValue.ScalarValue) ((AIiVariantValue.ListValue) locDecoded.getValue()).value().get(0);
        Assert.assertEquals(locValue.value().toWireValue().toString(), "7");
        Assert.assertEquals(locDecoded.getObject().getRawValue("key"), "7");
    }

    private static final String CUSTOMER_NS = "https://defs.dev.algites.eu/api/xmldefs/eu/algites/test/customer_1.xsd";

    @AIaDataObjectXmlSchema(namespace=CUSTOMER_NS, namespaceLocalName="CustomerRecord")
    public interface AIiCustomer extends AIiDataObject {
        @AIaDataObjectFieldXmlSchema(namespaceLocalName="id", valueKind=eu.algites.lib.data.dataobject.xmldefs.AInXmlValueKind.ATTRIBUTE)
        @AIaDataObjectField(dataFieldName="Id")
        String getId();
        @AIaDataObjectFieldXmlSchema(namespace=CUSTOMER_NS, namespaceLocalName="name")
        @AIaDataObjectField(dataFieldName="Name")
        String getName();
    }

    @AIaSmartDataObjectImplementationBinding(readContracts={AIiCustomer.class})
    public static class AIcCustomer extends AIcTypedSmartDataObject<AIcCustomer, AIcCustomerProxy> implements AIiCustomer {
        private final AIcCustomerProxy proxy = new AIcCustomerProxy(this);
        @Override public AIcCustomerProxy getReadOnlyProxy() { return proxy; }
        public String getId() { return (String) get_RawField("Id"); }
        public String getName() { return (String) get_RawField("Name"); }
    }

    public static final class AIcCustomerProxy extends AIcSmartDataObjectProxy<AIcCustomer> implements AIiCustomer {
        AIcCustomerProxy(AIcCustomer aSource) { super(aSource); }
        public String getId() { return (String) getReadOnlyRawField("Id"); }
        public String getName() { return (String) getReadOnlyRawField("Name"); }
    }

    public static final class AIcAlternateCustomer extends AIcCustomer { }

    @Test public void testTypedVariantQNameRoundtrip() throws Exception {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(AIcCustomer.class).register(AIcVariantFields.class).build();
        var locProvider = new AIcXmlFormatBindingProvider();
        var locReader = locProvider.createUnmarshaller();
        var locWriter = locProvider.createMarshaller();
        var locCustomer = (AIcCustomer) locReader.unmarshal(
                "<c:CustomerRecord xmlns:c='" + CUSTOMER_NS + "' id='C1'><c:name>Ada</c:name></c:CustomerRecord>",
                AIiCustomer.class, locRegistry);
        var locTyped = new AIcVariantSmartDataObject(locCustomer);
        var locRoot = new AIcVariantSmartDataObject();
        var locFallback = new AIcVariantSmartDataObject();
        locFallback.setField("fallback", true);
        locRoot.setField("mixed", java.util.List.of(locTyped, locFallback));
        String locText = locWriter.marshal(locRoot, locRegistry);
        var locFactory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
        locFactory.setNamespaceAware(true);
        var locDocument = locFactory.newDocumentBuilder().parse(new org.xml.sax.InputSource(new StringReader(locText)));
        var locElement = (org.w3c.dom.Element) locDocument.getElementsByTagNameNS("*", "item").item(0);
        String locQName = locElement.getAttributeNS(XMLConstants.W3C_XML_SCHEMA_INSTANCE_NS_URI, "type");
        String[] locParts = locQName.split(":");
        Assert.assertEquals(locElement.lookupNamespaceURI(locParts[0]), CUSTOMER_NS);
        Assert.assertEquals(locParts[1], "CustomerRecord");
        Assert.assertEquals(locElement.getAttribute("id"), "C1");
        Assert.assertEquals(locElement.getElementsByTagNameNS(CUSTOMER_NS, "name").item(0).getTextContent(), "Ada");
        var locSchemaFactory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        locSchemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        locSchemaFactory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        try (var locXsd = getClass().getResourceAsStream("variant-value_1.xsd")) {
            Assert.assertNotNull(locXsd);
            var locCustomerXsd = new StreamSource(new StringReader("""
                    <xs:schema xmlns:xs="http://www.w3.org/2001/XMLSchema"
                        targetNamespace="%s" elementFormDefault="qualified">
                      <xs:complexType name="CustomerRecord"><xs:sequence>
                        <xs:element name="name" type="xs:string"/>
                      </xs:sequence><xs:attribute name="id" type="xs:string" use="required"/></xs:complexType>
                    </xs:schema>""".formatted(CUSTOMER_NS)));
            locSchemaFactory.newSchema(new javax.xml.transform.Source[]{new StreamSource(locXsd), locCustomerXsd})
                    .newValidator().validate(new StreamSource(new StringReader(locText)));
        }
        var locDecoded = locReader.unmarshalVariant(locText, null, locRegistry);
        var locItems = (java.util.List<?>) locDecoded.getRawValue("mixed");
        var locDecodedTyped = (eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject) locItems.get(0);
        Assert.assertTrue(locDecodedTyped.isTyped());
        Assert.assertEquals(((AIcCustomer) locDecodedTyped.getTypedObject()).getName(), "Ada");
        Assert.assertFalse(((AIiVariantDataObject) locItems.get(1)).isTyped());
        Assert.assertTrue(locReader.unmarshalVariant(locWriter.marshal(locTyped, locRegistry), null, locRegistry).isTyped());
        var locField = (AIcVariantFields) locReader.unmarshal(
                "<VariantFields xmlns:i='http://www.w3.org/2001/XMLSchema-instance' xmlns:c='" + CUSTOMER_NS +
                "'><Value i:type='c:CustomerRecord' id='C2'><c:name>Bob</c:name></Value></VariantFields>",
                AIiVariantFields.class, locRegistry);
        var locObjectValue = (AIiVariantValue.ObjectValue) locField.getValue();
        Assert.assertEquals(((AIcCustomer) ((eu.algites.lib.data.smartdataobject.AIiVariantSmartDataObject)
                locObjectValue.value()).getTypedObject()).getId(), "C2");
        var locAmbiguous = AIcSmartDataObjectBindingRegistry.builder().register(AIcCustomer.class)
                .register(AIcAlternateCustomer.class).build();
        var locReadError = Assert.expectThrows(IllegalArgumentException.class,
                () -> locReader.unmarshalVariant(locText, null, locAmbiguous));
        Assert.assertTrue(locReadError.getMessage().contains("Ambiguous XML type binding"));
        var locWriteError = Assert.expectThrows(IllegalArgumentException.class,
                () -> locWriter.marshal(locRoot, locAmbiguous));
        Assert.assertTrue(locWriteError.getMessage().contains("Ambiguous XML type binding"));
        Assert.expectThrows(IllegalArgumentException.class, () -> locReader.unmarshalVariant(locText, null,
                AIcSmartDataObjectBindingRegistry.builder().build()));
    }
}
