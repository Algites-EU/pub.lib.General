"""Immutable variant creation arguments."""
from dataclasses import dataclass
from .aii_variant_smart_data_object_factory_context import AIiVariantSmartDataObjectFactoryContext

@dataclass(frozen=True)
class AIcdVariantSmartDataObjectFactoryContext(AIiVariantSmartDataObjectFactoryContext):
    identity: object = None
    delegate: object = None
    def getSchemaIdentity(self): return self.identity
    def getTypedObject(self): return self.delegate
