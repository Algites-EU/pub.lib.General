"""Roundtrip of an open variant, preserving scalar kinds and nested identity."""
from decimal import Decimal
import xml.etree.ElementTree as ET
from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aic_standard_variant_smart_data_object_factory import AIcStandardVariantSmartDataObjectFactory
from eu.algites.lib.data.smartdataobject.impl.common.ais_variant_smart_data_objects import AIsVariantSmartDataObjects
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider import AIcXmlFormatBindingProvider

def test_variant_xml_roundtrip():
    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('tests', (AIcStandardVariantSmartDataObjectFactory(),))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        registry = AIcSmartDataObjectBindingRegistry.builder().build()
        identity = AIcdDataObjectSchemaIdentity('test.customer', 1)
        root = AIsVariantSmartDataObjects.fromData(None, {
            'child': {'$algitesVariant': {'schemaId': 'test.customer', 'schemaVersion': 1, 'fields': {'name': 'Ada'}}},
            'nullable': None,
            'values': [1, '1', True, None, Decimal('1.12345678901234567890'), 2**100]
        }, registry)
        provider = AIcXmlFormatBindingProvider()
        text = provider.createMarshaller().marshal(root, registry)
        assert 'kind=' not in text
        locXml = ET.fromstring(text)
        assert locXml.tag == '{https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd}variant'
        assert locXml.get('{http://www.w3.org/2001/XMLSchema-instance}type') == 'av:VariantObject'
        assert all(len(locField) == 1 and locField[0].tag == '{https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd}value' for locField in locXml)
        decoded = provider.createUnmarshaller().unmarshalVariant(text, None, registry)
        assert decoded.getRawValue('child').getSchemaIdentity() == identity
        assert list(decoded.getRawValue('values')) == [1, '1', True, None, Decimal('1.12345678901234567890'), 2**100]
        assert decoded.isRawFieldPresent('nullable')
        assert decoded.getRawValue('nullable') is None
        assert not decoded.isRawFieldPresent('missing')
        assert type(decoded.getRawValue('values')[2]) is bool
        assert type(decoded.getRawValue('values')[4]) is Decimal
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)

def test_variant_qname_scopes_and_standard_lexicals():
    from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider import _parse_xml, _read_variant
    locRoot = _parse_xml("""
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
      </v:variant>""")
    locResult = _read_variant(locRoot, aDeclaredObject=True)
    assert locResult == {'arbitrary key /': '  1  ', 'array': [True, 7, Decimal('.25'), None, {}], 'default QName': 'false'}
    assert type(locResult['array'][0]) is bool


def test_invalid_variant_xml():
    from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider import _parse_xml, _read_variant
    for locFragment in (
        '<v:value i:type="bad:string">text</v:value>',
        '<v:value xmlns:t="urn:foreign" i:type="t:string">text</v:value>',
        '<v:value i:type="s:decimal">1e2</v:value>',
        '<v:value i:type="s:integer">1_2</v:value>',
        '<v:value i:nil="true">not empty</v:value>',
        '<v:value i:type="s:boolean">yes</v:value>',
        '<v:value v:kind="string">old encoding</v:value>',
    ):
        locText = ('<v:variant xmlns:v="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd" xmlns:i="http://www.w3.org/2001/XMLSchema-instance" '
                   'xmlns:s="http://www.w3.org/2001/XMLSchema"><v:field name="bad">'
                   + locFragment + '</v:field></v:variant>')
        try:
            _read_variant(_parse_xml(locText), aDeclaredObject=True)
        except ValueError:
            pass
        else:
            raise AssertionError('Invalid variant XML accepted: ' + locFragment)


from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider_factory import AIcXmlFormatBindingProviderFactory


@AIaDataObjectXmlSchema(namespace_local_name='VariantFields')
class AIiVariantFields(AIiDataObject):
    @AIaDataObjectFieldXmlSchema(namespace_local_name='Scalar')
    @AIaDataObjectField(dataFieldName='Scalar')
    def getScalar(self) -> AIiVariantScalar: ...

    @AIaDataObjectFieldXmlSchema(namespace_local_name='Value')
    @AIaDataObjectField(dataFieldName='Value')
    def getValue(self) -> AIiVariantValue: ...

    @AIaDataObjectFieldXmlSchema(namespace_local_name='Object')
    @AIaDataObjectField(dataFieldName='Object')
    def getObject(self) -> AIiVariantDataObject: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(AIiVariantFields,))
class AIcVariantFields(AIcTypedSmartDataObject, AIiVariantFields):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)
    def getScalar(self) -> AIiVariantScalar: return self.get_RawField('Scalar')
    def getValue(self) -> AIiVariantValue: return self.get_RawField('Value')
    def getObject(self) -> AIiVariantDataObject: return self.get_RawField('Object')


def test_declared_variant_fields_roundtrip():
    locDiscovery = AIcCategoryProviderRegistry()
    locDiscovery.register_factories('tests', (AIcStandardVariantSmartDataObjectFactory(), AIcXmlFormatBindingProviderFactory()))
    locPrevious = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(locDiscovery)
    try:
        locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(AIcVariantFields).build()
        locProvider = AIcXmlFormatBindingProvider()
        locSource = """<VariantFields xmlns:v="https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd"
                  xmlns:i="http://www.w3.org/2001/XMLSchema-instance" xmlns:s="http://www.w3.org/2001/XMLSchema">
          <Scalar i:type="s:boolean">false</Scalar>
          <Value i:type="v:VariantArray"><v:item i:type="s:integer">7</v:item></Value>
          <Object><v:field name="key"><v:value i:type="s:string">7</v:value></v:field></Object>
        </VariantFields>"""
        locReader = locProvider.createUnmarshaller()
        locObject = locReader.unmarshal(locSource, AIiVariantFields, locRegistry)
        assert locObject.getScalar().toWireValue() is False
        assert isinstance(locObject.getValue(), AIiVariantValue.ListValue)
        assert locObject.getObject().getRawValue('key') == '7'
        locOutput = locProvider.createMarshaller().marshal(locObject, locRegistry)
        locRoot = ET.fromstring(locOutput)
        assert locRoot.find('Object').get('{http://www.w3.org/2001/XMLSchema-instance}type') is None
        locDecoded = locReader.unmarshal(locOutput, AIiVariantFields, locRegistry)
        assert locDecoded.getScalar().toWireValue() is False
        assert locDecoded.getValue().value[0].value.toWireValue() == 7
        assert locDecoded.getObject().getRawValue('key') == '7'
    finally:
        AIsCategoryProviderDiscovery.set_registry(locPrevious)


# The business type intentionally differs from its member names and wire wrappers.
_CUSTOMER_NS = 'https://defs.dev.algites.eu/api/xmldefs/eu/algites/test/customer_1.xsd'

from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind


@AIaDataObjectXmlSchema(namespace=_CUSTOMER_NS, namespace_local_name='CustomerRecord')
class AIiCustomer(AIiDataObject):
    @AIaDataObjectFieldXmlSchema(namespace_local_name='id', value_kind=AInXmlValueKind.ATTRIBUTE)
    @AIaDataObjectField(dataFieldName='Id')
    def getId(self) -> str: ...

    @AIaDataObjectFieldXmlSchema(namespace=_CUSTOMER_NS, namespace_local_name='name')
    @AIaDataObjectField(dataFieldName='Name')
    def getName(self) -> str: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(AIiCustomer,))
class AIcCustomer(AIcTypedSmartDataObject, AIiCustomer):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)
    def getId(self) -> str: return self.get_RawField('Id')
    def getName(self) -> str: return self.get_RawField('Name')


class AIcAlternateCustomer(AIcCustomer):
    pass


def test_typed_variant_xml_qname_roundtrip():
    from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider import _parse_xml, _VARIANT_NS
    locDiscovery = AIcCategoryProviderRegistry()
    locDiscovery.register_factories('tests', (AIcStandardVariantSmartDataObjectFactory(), AIcXmlFormatBindingProviderFactory()))
    locPrevious = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(locDiscovery)
    try:
        locRegistry = AIcSmartDataObjectBindingRegistry.builder().register(AIcCustomer).register(AIcVariantFields).build()
        locProvider = AIcXmlFormatBindingProvider()
        locReader = locProvider.createUnmarshaller()
        locWriter = locProvider.createMarshaller()
        locTyped = AIsVariantSmartDataObjects.create(None, locReader.unmarshal(
            f'<c:CustomerRecord xmlns:c="{_CUSTOMER_NS}" id="C1"><c:name>Ada</c:name></c:CustomerRecord>',
            AIiCustomer, locRegistry))
        locRoot = AIsVariantSmartDataObjects.create()
        locRoot.setField('mixed', [locTyped, AIsVariantSmartDataObjects.fromData(None, {'fallback': True}, locRegistry)])
        locText = locWriter.marshal(locRoot, locRegistry)
        locXml = _parse_xml(locText)
        locItem = locXml.find(f'.//{{{_VARIANT_NS}}}item')
        assert locItem.get('{http://www.w3.org/2001/XMLSchema-instance}type') == '{' + _CUSTOMER_NS + '}CustomerRecord'
        assert locItem.get('id') == 'C1'
        assert locItem.find('{' + _CUSTOMER_NS + '}name').text == 'Ada'
        locDecoded = locReader.unmarshalVariant(locText, None, locRegistry)
        locItems = locDecoded.getRawValue('mixed')
        assert locItems[0].isTyped()
        assert locItems[0].getTypedObject().getName() == 'Ada'
        assert not locItems[1].isTyped()
        assert locReader.unmarshalVariant(locWriter.marshal(locTyped, locRegistry), None, locRegistry).isTyped()
        locField = locReader.unmarshal(
            f'<VariantFields xmlns:i="http://www.w3.org/2001/XMLSchema-instance" xmlns:c="{_CUSTOMER_NS}">'
            '<Value i:type="c:CustomerRecord" id="C2"><c:name>Bob</c:name></Value></VariantFields>',
            AIiVariantFields, locRegistry)
        assert isinstance(locField.getValue(), AIiVariantValue.ObjectValue)
        assert locField.getValue().value.getTypedObject().getId() == 'C2'
        locAmbiguous = (AIcSmartDataObjectBindingRegistry.builder().register(AIcCustomer)
                        .register(AIcAlternateCustomer).build())
        for locOperation in (lambda: locReader.unmarshalVariant(locText, None, locAmbiguous),
                             lambda: locWriter.marshal(locRoot, locAmbiguous)):
            try:
                locOperation()
            except ValueError as locError:
                assert 'Ambiguous XML type binding' in str(locError)
            else:
                raise AssertionError('Ambiguous QName accepted')
        try:
            locReader.unmarshalVariant(locText, None, AIcSmartDataObjectBindingRegistry.builder().build())
        except ValueError as locError:
            assert 'xsi:type' in str(locError)
        else:
            raise AssertionError('Unregistered QName accepted')
    finally:
        AIsCategoryProviderDiscovery.set_registry(locPrevious)
