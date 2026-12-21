"""Unmarshal an external document using a purpose-scoped binding registry."""
from __future__ import annotations
from .ain_unmarshalling_dynamic_schema_handling_kind import AInUnmarshallingDynamicSchemaHandlingKind

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectUnmarshaller(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Restore an object graph, resolving implementation classes from a registry."""
    @abstractmethod
    def unmarshal(self, aText: str, aReadContract: type, aRegistry: object, aDynamicSchemaHandlingKind: AInUnmarshallingDynamicSchemaHandlingKind = AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> object: ...
    @abstractmethod
    def unmarshalVariant(self, aText: str, aIdentity: object, aRegistry: object,
                         aDynamicSchemaHandlingKind: AInUnmarshallingDynamicSchemaHandlingKind = AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> object: ...
