package eu.algites.lib.data.smartdataobject.impl.format.xml;


import org.testng.annotations.Test;
import eu.algites.lib.data.dataobject.*;
import eu.algites.lib.data.dataobject.jsondefs.*;
import eu.algites.lib.data.dataobject.xmldefs.*;
import eu.algites.lib.data.smartdataobject.impl.common.*;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.data.smartdataobject.impl.format.json.*;
import eu.algites.lib.data.smartdataobject.impl.format.yaml.*;
import eu.algites.lib.data.smartdataobject.impl.format.xml.*;

/**
 * Full independent-format roundtrip and ServiceLoader discovery regression.
 * Execute the TestNG regression method with format module service resources on classpath.
 *
 * @author linhart1
 */
public final class AItcSmartDataObjectFormatRoundtripTest {
    @AIaDataObjectJsonSchema(schemaId="person")
    @AIaDataObjectXmlSchema(namespace="urn:people", namespaceLocalName="Person")
    interface Person extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="name", order=8)
        @AIaDataObjectFieldXmlSchema(namespace="urn:people", namespaceLocalName="Name")
        String getName();
        @AIaDataObjectField(dataFieldName="age")
        @AIaDataObjectFieldXmlSchema(namespaceLocalName="age", valueKind=AInXmlValueKind.ATTRIBUTE)
        Integer getAge();
        @AIaDataObjectField(dataFieldName="address", order=1)
        @AIaDataObjectFieldXmlSchema(namespace="urn:people", namespaceLocalName="Address")
        Address getAddress();
    }
    @AIaDataObjectJsonSchema(schemaId="address")
    @AIaDataObjectXmlSchema(namespace="urn:addr", namespaceLocalName="Address")
    interface Address extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="city")
        @AIaDataObjectFieldXmlSchema(namespace="urn:addr", namespaceLocalName="City")
        String getCity();
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Address.class})
    public static class AddressSDO extends AIcTypedSmartDataObject implements Address {
        public AddressSDO() { }
        @Override public String getCity() { return (String)get_EffectiveField("City"); }
        public void setCity(String city) { set_RawField("City", city); }
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={Person.class})
    public static class PersonSDO extends AIcTypedSmartDataObject implements Person {
        public PersonSDO() { }
        @Override public String getName() { return (String)get_EffectiveField("Name"); }
        @Override public Integer getAge() { return (Integer)get_EffectiveField("Age"); }
        @AIaSmartDataObjectFieldImplementationBinding(implementationClass=AddressSDO.class)
        @Override public Address getAddress() { return (Address)get_EffectiveField("Address"); }
        public void setName(String name) { set_RawField("Name", name); }
        public void setAge(Integer age) { set_RawField("Age", age); }
        public void setAddress(Address address) { set_RawField("Address", address); }
    }
    /**
     * Runs the three codec roundtrips and verifies Java service discovery.
     *
     * @throws AssertionError if a format is missing or a roundtrip is invalid
     */
    @Test
    public void testRegression() {
        var registry = AIcSmartDataObjectBindingRegistry.builder()
                .register(PersonSDO.class).register(AddressSDO.class).build();
        AddressSDO address = new AddressSDO();
        address.setCity("Brno");
        PersonSDO person = new PersonSDO();
        person.setName("Příliš žluťoučký");
        person.setAge(42);
        person.setAddress(address);

        var catalog = AIsCategoryProviderDiscovery.getRegistry();
        var registrations = catalog.getAvailableFactoryMetadata(
                AIiSmartDataObjectFormatBindingProviderFactory.class);
        var formats = new java.util.LinkedHashSet<String>();
        for (var registration : registrations) {
            String category = registration.category();
            String providerId = registration.providerId();
            var provider = catalog.getInstance(AIiSmartDataObjectFormatBindingProviderFactory.class,
                    category, providerId, null);
            if (!category.equals(provider.getFormatId()) || !providerId.equals(provider.getProviderId()))
                throw new AssertionError("CPDiscovery binding identity mismatch");
            if (catalog.getInstance(AIiSmartDataObjectFormatBindingProviderFactory.class,
                    category, providerId, null) != provider)
                throw new AssertionError("Factory did not cache its binding provider");
            formats.add(category);
            String serialized = provider.createMarshaller().marshal(person, registry);
            if ("XML".equals(category)) {
                try {
                    var factory = javax.xml.parsers.DocumentBuilderFactory.newInstance();
                    factory.setNamespaceAware(true);
                    var root = factory.newDocumentBuilder().parse(new org.xml.sax.InputSource(
                            new java.io.StringReader(serialized))).getDocumentElement();
                    var children = new java.util.ArrayList<String>();
                    for (int i = 0; i < root.getChildNodes().getLength(); i++)
                        if (root.getChildNodes().item(i) instanceof org.w3c.dom.Element child)
                            children.add(child.getLocalName());
                    org.testng.Assert.assertEquals(children, java.util.List.of("Address", "Name"));
                } catch (Exception error) { throw new AssertionError(error); }
            }
            Person restored = (Person) provider.createUnmarshaller()
                    .unmarshal(serialized, Person.class, registry);
            if (!"Příliš žluťoučký".equals(restored.getName()) ||
                    restored.getAge() != 42 ||
                    !"Brno".equals(restored.getAddress().getCity())) {
                throw new AssertionError("Format roundtrip failed: " + category);
            }
        }
        if (!formats.equals(java.util.Set.of("XML", "JSON", "YAML")))
            throw new AssertionError("Missing or unexpected CPDiscovery format bindings: " + formats);
        System.out.println("OK: CPDiscovery format bindings and XML/JSON/YAML SDO roundtrips");
    }

    @AIaDataObjectJsonSchema(schemaId="tags")
    @AIaDataObjectXmlSchema(namespace="urn:tags", namespaceLocalName="Tags")
    interface Tags extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="tags")
        @AIaDataObjectFieldXmlSchema(namespace="urn:tags", namespaceLocalName="Tag")
        eu.algites.lib.common.set.AIiBoundedSet<String> getTags();
    }

    @AIaSmartDataObjectImplementationBinding(readContracts={Tags.class})
    public static class TagsSDO extends AIcTypedSmartDataObject implements Tags {
        @Override @SuppressWarnings("unchecked")
        public eu.algites.lib.common.set.AIiBoundedSet<String> getTags() {
            return (eu.algites.lib.common.set.AIiBoundedSet<String>) get_OrCreateCollectionField("Tags", false);
        }
    }

    @Test public void orderedSetRoundtripAndDuplicateRejection() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(TagsSDO.class).build();
        var locValue = new TagsSDO();
        locValue.getTags().addAll(java.util.List.of("b", "a"));
        var locProviders = java.util.List.of(new AIcJsonFormatBindingProvider(),
                new AIcYamlFormatBindingProvider(), new AIcXmlFormatBindingProvider());
        for (var locProvider : locProviders) {
            String locEncoded = locProvider.createMarshaller().marshal(locValue, locRegistry);
            Tags locRestored = (Tags) locProvider.createUnmarshaller().unmarshal(locEncoded, Tags.class, locRegistry);
            org.testng.Assert.assertEquals(new java.util.ArrayList<>(locRestored.getTags()), java.util.List.of("b","a"));
            String locDuplicate = switch (locProvider.getFormatId()) {
                case "JSON" -> "{\"tags\":[\"a\",\"a\"]}";
                case "YAML" -> "tags: [a, a]";
                default -> "<Tags xmlns=\"urn:tags\"><Tag>a</Tag><Tag>a</Tag></Tags>";
            };
            org.testng.Assert.expectThrows(IllegalArgumentException.class,
                    () -> locProvider.createUnmarshaller().unmarshal(locDuplicate, Tags.class, locRegistry));
        }
    }
    interface GenericPerson<T extends Address> extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="address")
        @AIaDataObjectFieldXmlSchema(namespace="urn:people", namespaceLocalName="Address")
        T getAddress();
    }
    @AIaDataObjectXmlSchema(namespace="urn:people", namespaceLocalName="GenericPerson")
    interface SpecializedPerson extends GenericPerson<Address> { }
    public static abstract class GenericPersonSDO<T extends Address> extends AIcTypedSmartDataObject implements GenericPerson<T> {
        @Override @SuppressWarnings("unchecked")
        public T getAddress() { return (T) get_EffectiveField("Address"); }
    }
    @AIaSmartDataObjectImplementationBinding(readContracts={SpecializedPerson.class})
    public static class SpecializedPersonSDO extends GenericPersonSDO<Address> implements SpecializedPerson { }

    @Test public void genericNestedXmlRoundtrip() {
        var registry = AIcSmartDataObjectBindingRegistry.builder()
                .register(SpecializedPersonSDO.class).register(AddressSDO.class).build();
        var provider = new AIcXmlFormatBindingProvider();
        String xml = "<GenericPerson xmlns=\"urn:people\"><Address><City xmlns=\"urn:addr\">Brno</City></Address></GenericPerson>";
        SpecializedPerson restored = (SpecializedPerson) provider.createUnmarshaller()
                .unmarshal(xml, SpecializedPerson.class, registry);
        org.testng.Assert.assertEquals(restored.getAddress().getCity(), "Brno");
        String encoded = provider.createMarshaller().marshal((SpecializedPersonSDO) restored, registry);
        SpecializedPerson again = (SpecializedPerson) provider.createUnmarshaller()
                .unmarshal(encoded, SpecializedPerson.class, registry);
        org.testng.Assert.assertEquals(again.getAddress().getCity(), "Brno");
    }

    @AIaDataObjectJsonSchema(schemaId="test.roundtrip.uri")
    @AIaDataObjectXmlSchema(namespace="urn:uri-test", namespaceLocalName="UriDocument")
    interface UriDocument extends AIiDataObject {
        @AIaDataObjectField(dataFieldName="uri")
        @AIaDataObjectFieldStringConstraints(format="uri")
        @AIaDataObjectFieldXmlSchema(namespace="urn:uri-test", namespaceLocalName="Uri")
        java.net.URI getUri();
    }

    @AIaSmartDataObjectImplementationBinding(readContracts={UriDocument.class})
    public static class UriDocumentSDO extends AIcTypedSmartDataObject implements UriDocument {
        @Override public java.net.URI getUri() {
            return (java.net.URI) get_EffectiveField("Uri");
        }
        public void setUri(java.net.URI aUri) { set_RawField("Uri", aUri); }
    }

    /** Preserve URI type and lexical representation in each format. */
    @Test
    public void uriScalarRoundtrip() {
        var locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(UriDocumentSDO.class).build();
        var locValue = new UriDocumentSDO();
        var locUri = java.net.URI.create("https://example.org/a%20b?q=x#section");
        locValue.setUri(locUri);
        for (var locProvider : java.util.List.of(new AIcJsonFormatBindingProvider(),
                new AIcYamlFormatBindingProvider(), new AIcXmlFormatBindingProvider())) {
            String locEncoded = locProvider.createMarshaller().marshal(locValue, locRegistry);
            UriDocument locRestored = (UriDocument) locProvider.createUnmarshaller()
                    .unmarshal(locEncoded, UriDocument.class, locRegistry);
            org.testng.Assert.assertEquals(locRestored.getUri().toString(), locUri.toString());
        }
        org.testng.Assert.expectThrows(IllegalArgumentException.class,
                () -> locValue.setUri(java.net.URI.create("../relative")));
    }
}
