"""Verify real format entry points capture a snapshot before parsing."""
from unittest.mock import patch
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.data.smartdataobject.impl.common.ain_unmarshalling_dynamic_schema_handling_kind import AInUnmarshallingDynamicSchemaHandlingKind as Handling
from eu.algites.lib.data.smartdataobject.impl.format.json import aic_json_format_binding_provider as json_provider
from eu.algites.lib.data.smartdataobject.impl.format.yaml import aic_yaml_format_binding_provider as yaml_provider
from eu.algites.lib.data.smartdataobject.impl.format.xml import aic_xml_format_binding_provider as xml_provider
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_format_binding_provider_factory import AIcXmlFormatBindingProviderFactory
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry


class Late(AIiDataObject):
    @AIaDataObjectField(dataFieldName='name')
    def getName(self) -> str: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Late,))
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT,
                                            namespace_local_name='Late')
class LateSDO(AIcTypedSmartDataObject, Late):
    def __init__(self, aMapping=None): super().__init__(aMapping)
    @AIaDataObjectFieldXmlSchema(namespace_local_name='Name')
    def getName(self) -> str: return self.get_EffectiveField('Name')


def test_real_format_binding_visibility():
    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('xml', (AIcXmlFormatBindingProviderFactory(),))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        cases = [
            (json_provider.AIcJsonFormatBindingProvider(), json_provider.json, 'loads', '{"name":"Ada"}'),
            (yaml_provider.AIcYamlFormatBindingProvider(), yaml_provider.yaml, 'load', 'name: Ada'),
            (xml_provider.AIcXmlFormatBindingProvider(), xml_provider.ET, 'iterparse', '<Late><Name>Ada</Name></Late>'),
        ]
        for provider, parser, function, data in cases:
            for fresh in (False, True):
                registry = AIcSmartDataObjectBindingRegistry.builder().build()
                original = getattr(parser, function)
                registered = False
                def parse(*args, **kwargs):
                    nonlocal registered
                    registry.register(LateSDO)
                    registered = True
                    return original(*args, **kwargs)
                with patch.object(parser, function, parse):
                    if fresh:
                        result = provider.createUnmarshaller().unmarshal(data, Late, registry,
                            Handling.SCHEMA_BINDING_ALWAYS_FRESH)
                        assert result.getName() == 'Ada'
                    else:
                        try: provider.createUnmarshaller().unmarshal(data, Late, registry)
                        except ValueError: pass
                        else: raise AssertionError('Operation snapshot observed a later registration')
                assert registered, 'Parser hook did not register the implementation'
                assert provider.createUnmarshaller().unmarshal(data, Late, registry).getName() == 'Ada'
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_variant_json_yaml_late_schema():
    from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
    from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
    from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity
    from eu.algites.lib.data.smartdataobject.impl.common.aic_standard_variant_smart_data_object_factory import AIcStandardVariantSmartDataObjectFactory
    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('variant', (AIcStandardVariantSmartDataObjectFactory(),))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        @AIaDataObjectJsonSchema('test.late', 1)
        @AIaDataObjectYamlSchema('test.late', 1)
        @AIaSmartDataObjectImplementationBinding(readContracts=(Late,))
        class LateVariantSDO(LateSDO):
            pass
        identity = AIcdDataObjectSchemaIdentity('test.late', 1, 'protocol-url')
        for provider, data in ((json_provider.AIcJsonFormatBindingProvider(), '{"name":"Ada"}'),
                               (yaml_provider.AIcYamlFormatBindingProvider(), 'name: Ada')):
            registry = AIcSmartDataObjectBindingRegistry.builder().build()
            first = provider.createUnmarshaller().unmarshalVariant(data, identity, registry)
            assert not first.isTyped() and first.getSchemaIdentity() == identity
            registry.register(LateVariantSDO)
            later = provider.createUnmarshaller().unmarshalVariant(data, identity, registry)
            assert later.isTyped() and later.getTypedObject().getName() == 'Ada'
            assert later.getSchemaIdentity() == identity
            encoded = provider.createMarshaller().marshal(later, registry)
            assert provider.createUnmarshaller().unmarshalVariant(encoded, identity, registry).isTyped()
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)
