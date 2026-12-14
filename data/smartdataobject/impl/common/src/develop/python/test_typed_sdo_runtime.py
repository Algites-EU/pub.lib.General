"""Typed runtime metadata is class-owned while values remain instance-owned."""
from inspect import isabstract
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject
from eu.algites.lib.data.smartdataobject.aii_typed_smart_data_object import AIiTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry


class Sample(AIcTypedSmartDataObject):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    @AIaDataObjectField(dataFieldName='Name')
    def getName(self) -> str:
        return self.get_EffectiveField('Name')

    def setName(self, aName: str):
        self.set_RawField('Name', aName)


def test_typed_metadata_is_class_owned():
    assert isabstract(AIcSmartDataObject)
    assert isabstract(AIcTypedSmartDataObject)
    locFirst = Sample()
    locSecond = Sample()
    assert isinstance(locFirst, AIiTypedSmartDataObject)
    assert isinstance(locFirst, AIiSmartDataObject)
    assert locFirst._metadata() is locSecond._metadata()
    assert locFirst._metadata() is AIsSmartDataObjectMetadataRegistry.forType(Sample)
    locFirst.setName('One')
    assert locFirst.getName() == 'One'
    assert not locSecond.isRawFieldPresent('Name')
    assert all(value is not locFirst._metadata() for value in vars(locFirst).values())
    try:
        AIsSmartDataObjectMetadataRegistry.forType(AIcSmartDataObject)
    except TypeError:
        pass
    else:
        raise AssertionError('The typed registry accepted the general implementation base')
