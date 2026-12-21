"""Read-only variant data object contract."""
from .aii_data_object import AIiDataObject

class AIiVariantDataObject(AIiDataObject, abstract=True):
    def getSchemaIdentity(self): raise NotImplementedError
    def isTyped(self): raise NotImplementedError
    def getFieldNames(self): raise NotImplementedError
    def isRawFieldPresent(self, aSemanticFieldName): raise NotImplementedError
    def getRawValue(self, aSemanticFieldName): raise NotImplementedError
    def getEffectiveValue(self, aSemanticFieldName): raise NotImplementedError
    def getTypedObject(self) -> AIiDataObject | None: raise NotImplementedError
