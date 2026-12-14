from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue as V
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_factory import _convert
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_data_tree import AIsSmartDataObjectDataTree as Tree
from eu.algites.lib.data.smartdataobject.impl.common.ais_sdo_value_metadata import resolve, Kind
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry
from eu.algites.lib.data.smartdataobject.impl.common.aic_variant_smart_data_object import AIcVariantSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_standard_variant_smart_data_object_factory import AIcStandardVariantSmartDataObjectFactory
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry

def test_recursive_variant_value():
    discovery = AIcCategoryProviderRegistry()
    discovery.register_factories('tests', (AIcStandardVariantSmartDataObjectFactory(),))
    previous = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(discovery)
    try:
        registry = AIcSmartDataObjectBindingRegistry.builder().build()
        raw = [None, True, 42, {'x': 'abc'}, [1, '2']]
        value = _convert(raw, V, None, 'Value', registry, {})
        assert isinstance(value, V.ListValue)
        assert Tree.toVariantValueData(value, registry) == raw
        assert resolve(value).getKind() is Kind.COLLECTION
        obj = AIcVariantSmartDataObject()
        obj.setField('value', value)
        clone = obj.deepClone()
        assert clone == obj
        clone.getRawValue('value').value[3].value.setField('x', 'changed')
        assert obj.getRawValue('value').value[3].value.getRawValue('x') == 'abc'
        assert clone != obj
        assert obj.getReadOnlyProxy().getRawValue('value').value[3].value.getRawValue('x') == 'abc'
        assert obj.get_DeeplyRawValuesValidationIssues() == []
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_variant_presence_metadata_and_operations():
    from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar as Scalar
    import pytest
    locSource = AIcVariantSmartDataObject()
    locTarget = AIcVariantSmartDataObject()
    locMetadata = locSource._metadata()
    locChild = AIcVariantSmartDataObject()
    locChild.setField('name', 'original')
    locValue = V.ListValue((V.ScalarValue(Scalar.fromValue(None)), V.ObjectValue(locChild)))
    locSource.setField('value', locValue)
    locSource.setField('null', None)
    assert locSource.isRawFieldPresent('null')
    assert not locSource.isRawFieldPresent('missing')
    assert {f.getSemanticFieldName() for f in locMetadata.getFields()} == {'value', 'null'}
    assert not locTarget.getFieldNames()
    locTarget.assignFromDeepCloneOf(locSource)
    assert locTarget == locSource
    assert hash(locTarget) == hash(locSource)
    locTarget.getRawValue('value').value[1].value.setField('name', 'changed')
    assert locChild.getRawValue('name') == 'original'
    locTarget.mergeFromDeepCloneOf(locSource)
    assert locTarget == locSource
    locProxy = locSource.getReadOnlyProxy().getRawValue('value').value[1].value
    with pytest.raises(AttributeError):
        locProxy.setField('name', 'changed')
    locSource.unsetField('null')
    assert not locSource.isRawFieldPresent('null')
    assert {f.getSemanticFieldName() for f in locMetadata.getFields()} == {'value'}
