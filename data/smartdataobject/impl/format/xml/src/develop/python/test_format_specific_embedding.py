"""Roundtrip tests for independent wire wrappers and ordered mixed content."""
from dataclasses import dataclass
import json
import yaml

from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_field_json_schema import AIaDataObjectFieldJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_field_yaml_schema import AIaDataObjectFieldYamlSchema
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider import AIcXmlFormatBindingProvider
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider_factory import AIcXmlFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_format_binding_provider import AIcJsonFormatBindingProvider
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_format_binding_provider import AIcYamlFormatBindingProvider
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry


class Content:
    __data_object_choice_variant_imports__ = (f'{__name__}:Text', f'{__name__}:Name')


@AIaDataObjectFieldJsonSchema(embedded=True)
@AIaDataObjectFieldYamlSchema(embedded=True)
@AIaDataObjectFieldXmlSchema(embedded=True)
@dataclass(frozen=True)
class Text(Content):
    value: str

    @AIaDataObjectField(dataFieldName='Text', order=0, presence=AInFieldPresenceKind.REQUIRED, allows_null=False)
    def getText(self) -> str: return self.value


@dataclass(frozen=True)
class Name(Content):
    value: str

    @AIaDataObjectFieldXmlSchema(namespace_local_name='Name')
    @AIaDataObjectField(dataFieldName='Name', order=0, presence=AInFieldPresenceKind.REQUIRED, allows_null=False)
    def getName(self) -> str: return self.value


@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT, namespace_local_name='Message')
class Message(AIiDataObject):

    @AIaDataObjectFieldXmlSchema(namespace_local_name='Language', value_kind=AInXmlValueKind.ATTRIBUTE)
    @AIaDataObjectField(dataFieldName='Language')
    def getLanguage(self) -> str: ...

    @AIaDataObjectFieldXmlSchema(embedded=True)
    @AIaDataObjectField(dataFieldName='Content')
    def getContent(self) -> AIiBoundedList[Content]: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Message,))
class MessageSDO(AIcTypedSmartDataObject, Message):
    def __init__(self, aMapping=None): super().__init__(aMapping)
    def getLanguage(self) -> str: return self.get_RawField('Language')
    def getContent(self) -> AIiBoundedList[Content]: return self.get_RawField('Content')


def test_mixed_content_roundtrip():
    old = AIsCategoryProviderDiscovery._registry
    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('format-embedding', (AIcXmlFormatBindingProviderFactory(),))
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        registry = AIcSmartDataObjectBindingRegistry.builder().register(MessageSDO).build()
        expected = {'Language': 'en', 'Content': ['Hello ', {'Name': 'John'}, '.']}
        xml = '<Message Language="en">Hello <Name>John</Name>.</Message>'
        for provider, source, parse in (
            (AIcJsonFormatBindingProvider(), json.dumps(expected), json.loads),
            (AIcYamlFormatBindingProvider(), yaml.safe_dump(expected), yaml.safe_load),
            (AIcXmlFormatBindingProvider(), xml, lambda value: value),
        ):
            restored = provider.createUnmarshaller().unmarshal(source, Message, registry)
            assert list(restored.getContent()) == [Text('Hello '), Name('John'), Text('.')]
            output = provider.createMarshaller().marshal(restored, registry)
            assert parse(output) == (xml if isinstance(provider, AIcXmlFormatBindingProvider) else expected)
    finally:
        AIsCategoryProviderDiscovery.set_registry(old)


class Selection(AIiDataObject):
    @AIaDataObjectFieldJsonSchema(embedded=True)
    @AIaDataObjectField(dataFieldName='SelectedContent')
    def getSelection(self) -> Content: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Selection,))
class SelectionSDO(AIcTypedSmartDataObject, Selection):
    def __init__(self, aMapping=None): super().__init__(aMapping)
    def getSelection(self) -> Content: return self.get_RawField('Selection')


def test_json_embedding_does_not_change_yaml_data_field_name():
    registry = AIcSmartDataObjectBindingRegistry.builder().register(SelectionSDO).build()
    json_provider = AIcJsonFormatBindingProvider()
    yaml_provider = AIcYamlFormatBindingProvider()
    value = json_provider.createUnmarshaller().unmarshal('{"Name":"John"}', Selection, registry)
    assert value.getSelection() == Name('John')
    assert json.loads(json_provider.createMarshaller().marshal(value, registry)) == {'Name': 'John'}
    assert yaml.safe_load(yaml_provider.createMarshaller().marshal(value, registry)) == {'SelectedContent': {'Name': 'John'}}
    restored = yaml_provider.createUnmarshaller().unmarshal('SelectedContent: {Name: John}', Selection, registry)
    assert restored.getSelection() == Name('John')
