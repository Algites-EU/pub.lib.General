from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import (
    AIiSdoMergePolicy, AIngListMergeStrategy_1, AIngValueMergeStrategy_1)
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
    locMerged = locTarget.getRawValue('value').value
    assert len(locMerged) == 3
    assert locMerged[0] == locValue.value[0]
    assert locMerged[1].value.getRawValue('name') == 'changed'
    assert locMerged[2].value.getRawValue('name') == 'original'
    assert locMerged[2].value is not locChild
    locProxy = locSource.getReadOnlyProxy().getRawValue('value').value[1].value
    with pytest.raises(AttributeError):
        locProxy.setField('name', 'changed')
    locSource.unsetField('null')
    assert not locSource.isRawFieldPresent('null')
    assert {f.getSemanticFieldName() for f in locMetadata.getFields()} == {'value'}


def _object(aField, aValue):
    locObject = AIcVariantSmartDataObject()
    locObject.setField(aField, aValue)
    return locObject


def _root(aValue):
    return _object('value', aValue)


def test_merge_variant_objects_with_same_field():
    locChild = _object('name', 'changed')
    locSource = _root(V.ObjectValue(_object('name', 'original')))
    locTarget = _root(V.ObjectValue(locChild))
    locTarget.mergeFromDeepCloneOf(locSource)
    assert locTarget.getRawValue('value').value is locChild
    assert locChild.getRawValues() == {'name': 'original'}


def test_merge_variant_objects_with_different_fields():
    locChild = _object('left', 'existing')
    locSource = _root(V.ObjectValue(_object('right', 'incoming')))
    locTarget = _root(V.ObjectValue(locChild))
    locTarget.mergeFromDeepCloneOf(locSource)
    assert locTarget.getRawValue('value').value is locChild
    assert locChild.getRawValues() == {'left': 'existing', 'right': 'incoming'}


def test_merge_variant_list_append_distinct_items():
    class AppendPolicy(AIiSdoMergePolicy):
        def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1:
            return AIngListMergeStrategy_1.APPEND_DISTINCT_ITEMS

    locExisting = V.ObjectValue(_object('name', 'existing'))
    locIncoming = V.ObjectValue(_object('name', 'incoming'))
    locTarget = _root(V.ListValue((locExisting,)))
    locSource = _root(V.ListValue((V.ObjectValue(_object('name', 'existing')), locIncoming)))
    locTarget.mergeFromDeepCloneOf(locSource, AppendPolicy())
    locItems = locTarget.getRawValue('value').value
    assert locItems == (locExisting, locIncoming)
    assert locItems[0].value is locExisting.value
    assert locItems[1].value is not locIncoming.value


def test_merge_variant_list_replace_value():
    class ReplacePolicy(AIiSdoMergePolicy):
        def valueStrategy(self, aPath: str) -> AIngValueMergeStrategy_1:
            return AIngValueMergeStrategy_1.REPLACE_VALUE

    locIncoming = V.ObjectValue(_object('name', 'incoming'))
    locSource = _root(V.ListValue((locIncoming,)))
    locTarget = _root(V.ListValue((V.ObjectValue(_object('name', 'existing')),)))
    locTarget.mergeFromDeepCloneOf(locSource, ReplacePolicy())
    assert locTarget == locSource
    locItems = locTarget.getRawValue('value').value
    assert locItems == (locIncoming,)
    assert locItems[0].value is not locIncoming.value


def test_variant_immutable_containers_and_live_objects():
    from dataclasses import FrozenInstanceError
    from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar as Scalar
    import pytest
    locChild = AIcVariantSmartDataObject()
    locItems = [V.ObjectValue(locChild)]
    locValue = V.ListValue(locItems)
    locItems.clear()
    assert len(locValue.value) == 1
    assert V.ListValue([]).value == ()
    assert V.ObjectValue(locChild).value.getFieldNames() == ()
    with pytest.raises(FrozenInstanceError):
        locValue.value = ()
    with pytest.raises(TypeError):
        V.ListValue([None])
    locChild.setField('enabled', V.ScalarValue(Scalar.fromValue(True)))
    assert locValue.value[0].value.getRawValue('enabled').value.toWireValue() is True


def test_dynamic_metadata_concurrent_resolution():
    from concurrent.futures import ThreadPoolExecutor
    from eu.algites.lib.data.smartdataobject.impl.common.ais_sdo_value_metadata import NULL_TYPE
    from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar as Scalar

    def run(aIndex):
        locObject = AIcVariantSmartDataObject()
        locMetadata = locObject._metadata()
        locName = f'field{aIndex}'
        locField = locMetadata.getField(locName)
        for locValue, locKind in [(True, Kind.SCALAR), (42, Kind.SCALAR),
                                  (V.ListValue([]), Kind.COLLECTION),
                                  (V.ScalarValue(Scalar.fromValue(None)), Kind.NULL)]:
            locObject.setField(locName, locValue)
            locSpecific = locField.getSpecificValueMetadata(locObject.getRawValue(locName))
            assert locSpecific.getKind() is locKind
            if locKind is Kind.NULL:
                assert locSpecific is NULL_TYPE
            assert tuple(f.getSemanticFieldName() for f in locMetadata.getFields()) == (locName,)
        locObject.unsetField(locName)
        assert not locMetadata.getFields()
        return locObject

    with ThreadPoolExecutor(max_workers=8) as locExecutor:
        locObjects = list(locExecutor.map(run, range(32)))
    assert all(not locObject.getFieldNames() for locObject in locObjects)
