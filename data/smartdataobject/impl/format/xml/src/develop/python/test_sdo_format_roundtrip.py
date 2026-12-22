"""Cross-format roundtrip checks for independent SDO binding implementations."""
from __future__ import annotations

import pytest

from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema

from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_field_implementation_binding import AIaSmartDataObjectFieldImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider import AIcXmlFormatBindingProvider
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_format_binding_provider import AIcJsonFormatBindingProvider
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_format_binding_provider import AIcYamlFormatBindingProvider
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider_factory import AIcXmlFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_format_binding_provider_factory import AIcJsonFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_format_binding_provider_factory import AIcYamlFormatBindingProviderFactory


class Address(AIiDataObject):
    """Read-only contract for a namespaced XML nested object."""

    @AIaDataObjectField(dataFieldName='city')
    def getCity(self) -> str: ...


@AIaDataObjectJsonSchema(schema_id="test.roundtrip.address", schema_version=1)
@AIaDataObjectYamlSchema(schema_id="test.roundtrip.address", schema_version=1)
@AIaSmartDataObjectImplementationBinding(readContracts=(Address,))
@AIaDataObjectXmlSchema(namespace='urn:addr', namespace_local_name='Address')
class AddressSDO(AIcTypedSmartDataObject, Address):
    """Generated-style address implementation."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)



    @AIaDataObjectFieldXmlSchema(namespace='urn:addr', namespace_local_name='City')
    def getCity(self) -> str:
        """Read the current city value."""
        return self.get_EffectiveField('City')


class Person(AIiDataObject):
    """Read-only contract for scalars and nested SDO objects."""

    @AIaDataObjectField(dataFieldName='name', order=8)
    def getName(self) -> str: ...

    @AIaDataObjectField(dataFieldName='age')
    def getAge(self) -> int: ...

    @AIaDataObjectField(dataFieldName='address', order=1)
    def getAddress(self) -> Address: ...


@AIaDataObjectJsonSchema(schema_id="test.roundtrip.person", schema_version=1)
@AIaDataObjectYamlSchema(schema_id="test.roundtrip.person", schema_version=1)
@AIaSmartDataObjectImplementationBinding(readContracts=(Person,))
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT, namespace='urn:people', namespace_local_name='Person')
class PersonSDO(AIcTypedSmartDataObject, Person):
    """Generated-style person implementation with explicit address binding."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)



    @AIaDataObjectFieldXmlSchema(namespace='urn:people', namespace_local_name='Name')
    def getName(self) -> str:
        """Read the person's name."""
        return self.get_EffectiveField('Name')

    @AIaDataObjectFieldXmlSchema(namespace_local_name='age', value_kind=AInXmlValueKind.ATTRIBUTE)
    def getAge(self) -> int:
        """Read the person's age."""
        return self.get_EffectiveField('Age')

    @AIaDataObjectFieldXmlSchema(namespace='urn:people', namespace_local_name='Address')
    @AIaSmartDataObjectFieldImplementationBinding(implementationClass=AddressSDO)
    def getAddress(self) -> Address:
        """Read the nested address."""
        return self.get_EffectiveField('Address')


def _registry():
    if AIsCategoryProviderDiscovery._registry is None or not AIsCategoryProviderDiscovery._registry.get_available_categories(
            AIiSmartDataObjectFormatBindingProviderFactory):
        catalog = AIcCategoryProviderRegistry()
        catalog.register_factories('format-bindings', (AIcXmlFormatBindingProviderFactory(),
                                   AIcJsonFormatBindingProviderFactory(), AIcYamlFormatBindingProviderFactory()))
        AIsCategoryProviderDiscovery.set_registry(catalog)
    return (AIcSmartDataObjectBindingRegistry.builder()
            .register(PersonSDO).register(AddressSDO).build())


def _person() -> PersonSDO:
    address = AddressSDO()
    address.set_RawField('City', 'Brno')
    person = PersonSDO()
    person.set_RawField('Name', 'Příliš žluťoučký')
    person.set_RawField('Age', 42)
    person.set_RawField('Address', address)
    return person


@pytest.mark.parametrize('provider_class',
                         (AIcJsonFormatBindingProvider, AIcYamlFormatBindingProvider,
                          AIcXmlFormatBindingProvider))
def test_nested_roundtrip(provider_class) -> None:
    """Preserve nested SDO, accented text and numeric type in all three codecs."""
    registry = _registry()
    provider = provider_class()
    encoded = provider.createMarshaller().marshal(_person(), registry)
    restored = provider.createUnmarshaller().unmarshal(encoded, Person, registry)
    assert type(restored) is PersonSDO
    assert restored.getName() == 'Příliš žluťoučký'
    assert restored.getAge() == 42
    assert type(restored.getAddress()) is AddressSDO
    assert restored.getAddress().getCity() == 'Brno'
    assert 'Příliš žluťoučký' in encoded
    if provider.getFormatId() == 'XML':
        assert 'urn:people' in encoded
        assert 'age="42"' in encoded
        assert 'urn:addr' in encoded
        from xml.etree import ElementTree as ET
        assert [child.tag for child in ET.fromstring(encoded)] == [
            '{urn:people}Address', '{urn:people}Name']


def test_metadata_provider_contributions_are_available() -> None:
    """Attach XML/JSON/YAML metadata without legacy cache or markers."""
    _registry()
    meta = AIsSmartDataObjectMetadataRegistry.forType(PersonSDO)
    assert {item.getFormatId() for item in meta.getFormatBindings()} == {'XML', 'JSON', 'YAML'}
    assert meta.getFormatBinding('XML', 'algites-xml').root_name == 'Person'


def test_xml_rejects_external_entities_and_repeated_scalar() -> None:
    """Reject DTDs and ambiguous repeated scalar elements."""
    registry = _registry()
    unmarshaller = AIcXmlFormatBindingProvider().createUnmarshaller()
    with pytest.raises(ValueError, match='DTD'):
        unmarshaller.unmarshal('<!DOCTYPE foo [<!ENTITY ex SYSTEM "file:///etc/passwd">]>'
                                 '<Person xmlns="urn:people"/>', Person, registry)
    with pytest.raises(ValueError, match='Repeated XML element'):
        unmarshaller.unmarshal('<Person xmlns="urn:people"><Name>A</Name><Name>B</Name></Person>',
                               Person, registry)


def test_xml_explicit_null_is_preserved() -> None:
    """Ensure explicitly present null differs from absence in XML."""
    registry = _registry()
    person = _person()
    person.set_RawField('Address', None)
    text = AIcXmlFormatBindingProvider().createMarshaller().marshal(person, registry)
    assert 'nil="true"' in text
    restored = AIcXmlFormatBindingProvider().createUnmarshaller().unmarshal(text, Person, registry)
    assert restored.isRawFieldPresent('Address')
    assert restored.getAddress() is None


def test_inherited_python_field_constraints() -> None:
    """A descendant's getter retains declared constraints and can refine them."""
    from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
    from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
    from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
    from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints

    class Base(AIiDataObject):
        @AIaDataObjectFieldStringConstraints(min_length=3)
        @AIaDataObjectField(dataFieldName='code')
        def getCode(self) -> str: ...

        @AIaDataObjectFieldNumericConstraints(minimum='10', maximum='20')
        @AIaDataObjectField(dataFieldName='quantity')
        def getQuantity(self) -> int: ...

        @AIaDataObjectFieldListConstraints(min_items=1, unique_items=True)
        @AIaDataObjectField(dataFieldName='labels')
        def getLabels(self) -> list[str]: ...

        @AIaDataObjectFieldObjectConstraints(min_properties=1)
        @AIaDataObjectField(dataFieldName='properties')
        def getProperties(self) -> dict[str, str]: ...

    @AIaSmartDataObjectImplementationBinding(readContracts=(Base,))
    class Implementation(AIcTypedSmartDataObject, Base):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        def getCode(self) -> str: return self.get_EffectiveField('Code')
        def getQuantity(self) -> int: return self.get_EffectiveField('Quantity')
        def getLabels(self) -> list[str]: return self.get_EffectiveField('Labels')
        def getProperties(self) -> dict[str, str]: return self.get_EffectiveField('Properties')

    md = AIsSmartDataObjectMetadataRegistry.forType(Implementation)
    assert md.getField('Code').getStringConstraints().min_length == 3
    assert md.getField('Quantity').getNumericConstraints().minimum == '10'
    assert md.getField('Labels').getListConstraints().unique_items
    assert md.getField('Properties').getObjectConstraints().min_properties == 1
    instance = Implementation()
    with pytest.raises(ValueError, match='String length'):
        instance.set_RawField('Code', 'ab')
    instance.set_RawField('Code', 'abc')
    with pytest.raises(ValueError, match='minimum'):
        instance.set_RawField('Quantity', 9)
    with pytest.raises(ValueError, match='maximum'):
        instance.set_RawField('Quantity', 21)
    instance.set_RawField('Quantity', 12)
    with pytest.raises(ValueError, match='List cardinality'):
        instance.set_RawField('Labels', [])
    with pytest.raises(ValueError, match='List uniqueness'):
        instance.set_RawField('Labels', ['a', 'a'])
    instance.set_RawField('Labels', ['a', 'b'])
    with pytest.raises(ValueError, match='Object cardinality'):
        instance.set_RawField('Properties', {})
    instance.set_RawField('Properties', {'x': 'y'})


def test_json_and_yaml_reject_duplicate_keys() -> None:
    """Both data-mapping providers reject duplicate canonical field names."""
    registry = _registry()
    with pytest.raises(ValueError, match='Duplicate'):
        AIcJsonFormatBindingProvider().createUnmarshaller().unmarshal(
            '{"name":"A","name":"B"}', Person, registry)
    with pytest.raises(ValueError, match='Duplicate'):
        AIcYamlFormatBindingProvider().createUnmarshaller().unmarshal(
            '"name": "A"\n"name": "B"\n', Person, registry)


from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet

class Tags(AIiDataObject):
    @AIaDataObjectField(dataFieldName='tags')
    def getTags(self) -> AIiBoundedSet[str]: ...


@AIaDataObjectJsonSchema(schema_id="test.roundtrip.tags", schema_version=1)
@AIaDataObjectYamlSchema(schema_id="test.roundtrip.tags", schema_version=1)
@AIaSmartDataObjectImplementationBinding(readContracts=(Tags,))
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT,
                                           namespace='urn:tags', namespace_local_name='Tags')
class TagsSDO(AIcTypedSmartDataObject, Tags):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    @AIaDataObjectFieldXmlSchema(namespace='urn:tags', namespace_local_name='Tag')
    def getTags(self) -> AIiBoundedSet[str]:
        return self.get_OrCreateCollectionField('Tags', False)


@pytest.mark.parametrize('provider_class,duplicate', [
    (AIcJsonFormatBindingProvider, '{"tags":["a","a"]}'),
    (AIcYamlFormatBindingProvider, 'tags: [a, a]'),
    (AIcXmlFormatBindingProvider, '<Tags xmlns="urn:tags"><Tag>a</Tag><Tag>a</Tag></Tags>'),
])
def test_ordered_set_roundtrip_and_duplicate_rejection(provider_class, duplicate):
    _registry()
    registry = AIcSmartDataObjectBindingRegistry.builder().register(TagsSDO).build()
    provider = provider_class()
    value = TagsSDO()
    value.getTags().addAll(['b', 'a'])
    encoded = provider.createMarshaller().marshal(value, registry)
    restored = provider.createUnmarshaller().unmarshal(encoded, Tags, registry)
    assert list(restored.getTags()) == ['b', 'a']
    with pytest.raises(ValueError, match='Duplicate set items'):
        provider.createUnmarshaller().unmarshal(duplicate, Tags, registry)


from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints


class UriDocument(AIiDataObject):
    @AIaDataObjectField(dataFieldName='uri')
    @AIaDataObjectFieldStringConstraints(format='uri')
    def getUri(self) -> AIcUri: ...


@AIaDataObjectJsonSchema(schema_id="test.roundtrip.uri", schema_version=1)
@AIaDataObjectYamlSchema(schema_id="test.roundtrip.uri", schema_version=1)
@AIaSmartDataObjectImplementationBinding(readContracts=(UriDocument,))
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT,
                         namespace='urn:uri-test', namespace_local_name='UriDocument')
class UriDocumentSDO(AIcTypedSmartDataObject, UriDocument):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    @AIaDataObjectFieldXmlSchema(namespace='urn:uri-test', namespace_local_name='Uri')
    def getUri(self) -> AIcUri:
        return self.get_EffectiveField('Uri')


@pytest.mark.parametrize('provider_class', (AIcJsonFormatBindingProvider,
                         AIcYamlFormatBindingProvider, AIcXmlFormatBindingProvider))
def test_uri_scalar_roundtrip(provider_class):
    """Preserve the nominal value and lexical spelling through each wire format."""
    _registry()
    registry = AIcSmartDataObjectBindingRegistry.builder().register(UriDocumentSDO).build()
    value = UriDocumentSDO()
    uri = AIcUri('https://example.org/a%20b?q=x#section')
    value.set_RawField('Uri', uri)
    provider = provider_class()
    encoded = provider.createMarshaller().marshal(value, registry)
    restored = provider.createUnmarshaller().unmarshal(encoded, UriDocument, registry)
    assert type(restored.getUri()) is AIcUri
    assert str(restored.getUri()) == str(uri)
    with pytest.raises(ValueError):
        value.set_RawField('Uri', AIcUri('../relative'))
