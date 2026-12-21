"""Mutable variant contract."""
from .aii_smart_data_object import AIiSmartDataObject
from .aii_typed_smart_data_object import AIiTypedSmartDataObject
from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject

class AIiVariantSmartDataObject(AIiSmartDataObject, AIiVariantDataObject, abstract=True):
    def setField(self, aName, aValue): raise NotImplementedError
    def unsetField(self, aName): raise NotImplementedError
    def getTypedObject(self) -> AIiTypedSmartDataObject | None: raise NotImplementedError
    def getReadOnlyProxy(self): raise NotImplementedError
