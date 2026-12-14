"""Mutable variant contract."""
from .aii_smart_data_object import AIiSmartDataObject
from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject

class AIiVariantSmartDataObject(AIiSmartDataObject, AIiVariantDataObject):
    def setField(self, aName, aValue): raise NotImplementedError
    def unsetField(self, aName): raise NotImplementedError
    def getTypedObject(self): raise NotImplementedError
    def getReadOnlyProxy(self): raise NotImplementedError
