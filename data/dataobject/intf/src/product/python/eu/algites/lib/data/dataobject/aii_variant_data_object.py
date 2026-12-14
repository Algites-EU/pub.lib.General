"""Read-only variant data object contract."""
from .aii_data_object import AIiDataObject

class AIiVariantDataObject(AIiDataObject):
    def getSchemaIdentity(self): raise NotImplementedError
    def isTyped(self): raise NotImplementedError
    def getFieldNames(self): raise NotImplementedError
    def isRawFieldPresent(self, aName): raise NotImplementedError
    def getRawValue(self, aName): raise NotImplementedError
    def getEffectiveValue(self, aName): raise NotImplementedError
    def getTypedReadOnlyObject(self): raise NotImplementedError
