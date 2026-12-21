"""Typed runtime metadata is registry-owned while values remain instance-owned."""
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


def test_typed_metadata_is_registry_owned():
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


class OrderRoot:
    @AIaDataObjectField(order=2147483647)
    def getZulu(self) -> str: return ''
    @AIaDataObjectField(order=1)
    def getAlpha(self) -> str: return ''
    @AIaDataObjectField()
    def getYankee(self) -> str: return ''
    @AIaDataObjectField()
    def getBeta(self) -> str: return ''


class OrderLeft(OrderRoot):
    @AIaDataObjectField(order=1)
    def getLeft(self) -> str: return ''


class OrderRight(OrderRoot):
    @AIaDataObjectField(order=1)
    def getRight(self) -> str: return ''


def test_local_field_order_and_diamond():
    class Both(AIcTypedSmartDataObject, OrderLeft, OrderRight, abstract=True):
        @AIaDataObjectField(order=16)
        def getOwn(self) -> str: return ''
        def getAlpha(self) -> str: return 'override'

    class Reversed(AIcTypedSmartDataObject, OrderRight, OrderLeft, abstract=True):
        pass

    def names(cls):
        return [f.getSemanticFieldName() for f in AIsSmartDataObjectMetadataRegistry.forType(cls).getFields()]

    assert names(Both) == ['Alpha', 'Zulu', 'Yankee', 'Beta', 'Left', 'Right', 'Own']
    assert names(Reversed) == ['Alpha', 'Zulu', 'Yankee', 'Beta', 'Right', 'Left']


def test_invalid_local_field_order():
    import pytest

    class Duplicate(AIcTypedSmartDataObject, abstract=True):
        @AIaDataObjectField(order=8)
        def getA(self) -> str: return ''
        @AIaDataObjectField(order=8)
        def getB(self) -> str: return ''

    class Negative(AIcTypedSmartDataObject, abstract=True):
        @AIaDataObjectField(order=-2)
        def getA(self) -> str: return ''

    for cls in (Duplicate, Negative):
        with pytest.raises(ValueError, match='field order'):
            AIsSmartDataObjectMetadataRegistry.forType(cls)


def test_registry_releases_recursive_implementation():
    import gc
    import weakref

    def create():
        class Parent(AIcTypedSmartDataObject, abstract=True):
            @AIaDataObjectField()
            def getNext(self): return None

        class Child(Parent, abstract=True):
            pass

        Parent.getNext.__annotations__['return'] = list[Child]
        metadata = AIsSmartDataObjectMetadataRegistry.forType(Child)
        assert metadata.getField('Next').getEffectiveReturnType() == list[Child]
        assert metadata.getImplementationClass() is Child
        assert '__sdo_new_runtime_metadata_cache__' not in Child.__dict__
        return weakref.ref(Parent), weakref.ref(Child), weakref.ref(Parent.getNext)

    references = create()
    gc.collect()
    assert all(reference() is None for reference in references)
