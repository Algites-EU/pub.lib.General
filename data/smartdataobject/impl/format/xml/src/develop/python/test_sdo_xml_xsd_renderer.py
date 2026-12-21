"""Schema-bound XML text renderer and CPDiscovery integration tests."""
import xml.etree.ElementTree as ET
import pytest
from collections.abc import Mapping
from eu.algites.lib.data.smartdataobject.aiid_virtual_field_value import AIidVirtualFieldValue

from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_xsd_sdo_string_renderer_factory import AIcXmlXsdSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider_factory import AIcXmlFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_xsd_sdo_string_renderer import AIcXmlXsdSdoStringRenderer
from eu.algites.lib.data.smartdataobject.impl.format.xml.ais_xml_text_format_profiles import AIsXmlTextFormatProfiles as Profiles
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as VM
from test_sdo_format_roundtrip import _registry, _person, PersonSDO


@pytest.fixture
def factories():
    """Activate the format metadata provider and the specialized renderer factory."""
    _registry()
    previous = AIsCategoryProviderDiscovery._registry
    registry = AIcCategoryProviderRegistry()
    registry.register_factories('xml-xsd', (AIcXmlXsdSdoStringRendererFactory(), AIcXmlFormatBindingProviderFactory()))
    AIsCategoryProviderDiscovery.set_registry(registry)
    try:
        yield registry
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_schema_qnames_nested_attributes_and_readback(factories):
    """Render root and nested XMLDEFS names without diagnostic pseudo-fields."""
    person = _person()
    raw_before = person.getRawValues().copy()
    rendered = person.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)
    root = ET.fromstring(rendered)
    assert root.tag == '{urn:people}Person'
    assert root.attrib == {'age': '42'}
    assert root.find('{urn:people}Name').text == 'Příliš žluťoučký'
    assert root.find('{urn:people}Address/{urn:addr}City').text == 'Brno'
    assert '$ref' not in rendered and 'sdo:graph' not in rendered
    assert person.getRawValues() == raw_before
    assert 'xmlns' in rendered


def test_raw_effective_presence_null_and_shared_nodes(factories):
    """Leave unset fields absent, represent explicit null and duplicate shared nodes."""
    person = PersonSDO()
    person.set_RawField('Name', '<&>')
    raw = person.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)
    assert ET.fromstring(raw).find('{urn:people}Name').text == '<&>'
    assert ET.fromstring(raw).find('{urn:people}Address') is None
    person.set_RawField('Address', None)
    result = ET.fromstring(person.toString_EffectiveValues(Profiles.XML_XSD, Ref.NO_REFERENCES))
    assert result.find('{urn:people}Address').get('{http://www.w3.org/2001/XMLSchema-instance}nil') == 'true'
    assert person.isRawFieldPresent('Address')


def test_unsupported_reference_mode_and_bad_characters(factories):
    """Never silently invent references or output malformed XML 1.0."""
    person = _person()
    with pytest.raises(ValueError, match='NO_REFERENCES'):
        person.toString_RawValues(Profiles.XML_XSD, Ref.REPEATED_OBJECTS)
    person.set_RawField('Name', 'bad\x00char')
    with pytest.raises(ValueError, match='XML 1.0'):
        person.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)


def test_reject_missing_xml_binding_and_wrong_profile(factories):
    """Do not pretend an arbitrary SDO is XSD-backed."""
    from test_sdo_format_fixture import NodeSDO
    node = NodeSDO()
    with pytest.raises(ValueError, match='Missing XML root declaration'):
        node.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)
    with pytest.raises(ValueError, match='xml-xsd-1'):
        AIcXmlXsdSdoStringRenderer(Profiles.XML_DIAGNOSTIC)
    with pytest.raises(ValueError, match='Unsupported XSD'):
        AIcXmlXsdSdoStringRendererFactory().create_instance('other', None)


def test_shared_nested_sdo_uses_one_virtual_snapshot(factories):
    """Reused XML nodes must not reevaluate time-dependent effective defaults."""
    from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
    from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
    from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
    from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
    from test_sdo_format_roundtrip import Address, AddressSDO

    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject

    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject

    class Pair(AIiDataObject):
        @AIaDataObjectField(dataFieldName='left')
        def getLeft(self) -> Address: ...
        @AIaDataObjectField(dataFieldName='right')
        def getRight(self) -> Address: ...

    @AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT, namespace='urn:pair', namespace_local_name='Pair')
    class PairSDO(AIcTypedSmartDataObject, Pair):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        def getLeft(self) -> Address: return self.get_EffectiveField('Left')
        def getRight(self) -> Address: return self.get_EffectiveField('Right')

    class CountingAddress(AddressSDO):
        count = 0
        def _toMapping(self, aMode: VM, aReadOnly: bool = False) -> Mapping[str, AIidVirtualFieldValue]:
            self.count += 1
            return super()._toMapping(aMode, aReadOnly)

    child = CountingAddress()
    child.set_RawField('City', 'Prague')
    parent = PairSDO()
    parent.set_RawField('Left', child)
    parent.set_RawField('Right', child)
    result = ET.fromstring(parent.toString_EffectiveValues(Profiles.XML_XSD, Ref.NO_REFERENCES))
    assert len(result) == 2
    assert all(el.find('{urn:addr}City').text == 'Prague' for el in result)
    assert child.count == 1


def test_xsd_xml_cycle_rejected(factories):
    """XSD profile must not silently encode back-references or recurse forever."""
    from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
    from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
    from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
    from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject

    class Node(AIiDataObject):
        @AIaDataObjectField(dataFieldName='next')
        def getNext(self) -> 'Node': ...

    @AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT, namespace='urn:node', namespace_local_name='Node')
    class NodeSDO(AIcTypedSmartDataObject, Node):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        def getNext(self) -> 'Node': return self.get_EffectiveField('Next')

    node = NodeSDO()
    node.set_RawField('Next', node)
    with pytest.raises(ValueError, match='cycle'):
        node.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)


def test_partial_xml_field_metadata_does_not_invent_a_root(factories):
    """Per-field QName hints alone do not provide an XML root declaration."""
    from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
    from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
    from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject

    class Bare(AIiDataObject):
        @AIaDataObjectField(dataFieldName='field')
        def getField(self) -> str: ...

    class BareSDO(AIcTypedSmartDataObject, Bare):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        @AIaDataObjectFieldXmlSchema(namespace_local_name='Field')
        def getField(self) -> str: return self.get_EffectiveField('Field')

    obj = BareSDO()
    obj.set_RawField('Field', 'hello')
    with pytest.raises(ValueError, match='Missing XML root declaration'):
        obj.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)


def test_explicit_order_then_unordered_interface_declaration_order(factories):
    """Order is explicit numeric positions first, remaining getters in source order."""
    from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
    from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
    from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
    from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind as Kind
    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject

    class Ordered(AIiDataObject):
        @AIaDataObjectField(dataFieldName='zulu')
        def getZulu(self) -> str: ...
        @AIaDataObjectField(dataFieldName='beta', order=2)
        def getBeta(self) -> str: ...
        @AIaDataObjectField(dataFieldName='gamma', order=0)
        def getGamma(self) -> str: ...
        @AIaDataObjectField(dataFieldName='alpha')
        def getAlpha(self) -> str: ...
        @AIaDataObjectField(dataFieldName='delta', order=1)
        def getDelta(self) -> str: ...

    @AIaDataObjectXmlSchema(definition_kind=Kind.ELEMENT,
                                                 namespace='urn:order', namespace_local_name='Ordered')
    class OrderedSDO(AIcTypedSmartDataObject, Ordered):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)


    obj = OrderedSDO()
    for semantic in ('Zulu', 'Beta', 'Gamma', 'Alpha', 'Delta'):
        obj.set_RawField(semantic, semantic)
    root = ET.fromstring(obj.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES))
    assert [child.tag for child in root] == ['gamma', 'delta', 'beta', 'zulu', 'alpha']


def test_type_only_cannot_be_used_as_global_xml_root(factories):
    """A named XSD TYPE cannot silently become a global ELEMENT root."""
    from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
    from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject

    @AIaDataObjectXmlSchema(namespace='urn:types', namespace_local_name='TypeOnly')
    class TypeOnly(AIiDataObject):
        pass

    class TypeOnlySDO(AIcTypedSmartDataObject, TypeOnly):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        pass

    with pytest.raises(ValueError, match='ELEMENT declaration, not TYPE'):
        TypeOnlySDO().toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)


def test_polymorphic_element_and_type_use_inherited_contracts(factories):
    """Inherited ELEMENT substitution changes QName; inherited TYPE changes xsi:type."""
    from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
    from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
    from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
    from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
    from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind as Kind
    from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject

    @AIaDataObjectXmlSchema(definition_kind=Kind.ELEMENT,
                                                 namespace='urn:animals', namespace_local_name='Animal')
    class Animal(AIiDataObject):
        @AIaDataObjectField(dataFieldName='name')
        def getName(self) -> str: ...

    @AIaDataObjectXmlSchema(definition_kind=Kind.ELEMENT,
                                                 namespace='urn:animals', namespace_local_name='Dog')
    class Dog(Animal):
        @AIaDataObjectField(dataFieldName='breed')
        def getBreed(self) -> str: ...

    class DogSDO(AIcTypedSmartDataObject, Dog):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        pass

    @AIaDataObjectXmlSchema(namespace='urn:types', namespace_local_name='BaseType')
    class BaseType(AIiDataObject):
        @AIaDataObjectField(dataFieldName='name')
        def getName(self) -> str: ...

    @AIaDataObjectXmlSchema(namespace='urn:types', namespace_local_name='DerivedType')
    class DerivedType(BaseType):
        @AIaDataObjectField(dataFieldName='extra')
        def getExtra(self) -> str: ...

    class DerivedSDO(AIcTypedSmartDataObject, DerivedType):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        pass

    class Container(AIiDataObject):
        @AIaDataObjectField(dataFieldName='pet')
        def getPet(self) -> Animal: ...
        @AIaDataObjectField(dataFieldName='detail')
        def getDetail(self) -> BaseType: ...

    @AIaDataObjectXmlSchema(definition_kind=Kind.ELEMENT,
                                                 namespace='urn:container', namespace_local_name='Container')
    class ContainerSDO(AIcTypedSmartDataObject, Container):
        def __init__(self, aMapping=None):
            super().__init__(aMapping)

        @AIaDataObjectFieldXmlSchema(namespace='urn:container', namespace_local_name='Detail')
        def getDetail(self) -> BaseType:
            return super().getDetail()

    dog = DogSDO()
    dog.set_RawField('Name', 'Karel')
    dog.set_RawField('Breed', 'Terrier')
    typed = DerivedSDO()
    typed.set_RawField('Name', 'N')
    typed.set_RawField('Extra', 'E')
    root_sdo = ContainerSDO()
    root_sdo.set_RawField('Pet', dog)
    root_sdo.set_RawField('Detail', typed)

    text = root_sdo.toString_RawValues(Profiles.XML_XSD, Ref.NO_REFERENCES)
    root = ET.fromstring(text)
    assert root[0].tag == '{urn:animals}Dog'
    assert root[0].find('breed').text == 'Terrier'
    assert root[1].tag == '{urn:container}Detail'
    assert root[1].get('{http://www.w3.org/2001/XMLSchema-instance}type').endswith(':DerivedType')
    assert 'urn:types' in text


def test_xml_datetime_lexical_form_matches_java_time():
    """XSD dateTime must use the T separator rather than Python's default space."""
    from datetime import date, datetime, time, timezone
    from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_xsd_sdo_string_renderer import _scalar

    assert _scalar(datetime(2026, 11, 20, 7, 14, 5)) == '2026-11-20T07:14:05'
    assert _scalar(datetime(2026, 11, 20, 7, 14, tzinfo=timezone.utc)) == '2026-11-20T07:14:00+00:00'
    assert _scalar(date(2026, 11, 20)) == '2026-11-20'
    assert _scalar(time(7, 14, 5)) == '07:14:05'
