"""Roundtrip of an open variant, preserving scalar kinds and nested identity."""
from decimal import Decimal
from eu.algites.lib.data.dataobject.aicd_data_object_schema_identity import AIcdDataObjectSchemaIdentity
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aic_standard_variant_smart_data_object_factory import AIcStandardVariantSmartDataObjectFactory
from eu.algites.lib.data.smartdataobject.impl.common.ais_variant_smart_data_objects import AIsVariantSmartDataObjects
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_format_binding_provider import AIcYamlFormatBindingProvider

def test_variant_yaml_roundtrip():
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
        provider = AIcYamlFormatBindingProvider()
        text = provider.createMarshaller().marshal(root, registry)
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
