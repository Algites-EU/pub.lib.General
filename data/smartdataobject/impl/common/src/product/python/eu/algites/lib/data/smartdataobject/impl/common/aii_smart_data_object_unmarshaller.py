"""Unmarshal an external document using a purpose-scoped binding registry."""
from __future__ import annotations
from typing import Protocol
from .ain_unmarshalling_dynamic_schema_handling_kind import AInUnmarshallingDynamicSchemaHandlingKind

class AIiSmartDataObjectUnmarshaller(Protocol):
    """Restore an object graph, resolving implementation classes from a registry."""
    def unmarshal(self, aText: str, aReadContract: type, aRegistry: object, aDynamicSchemaHandlingKind: AInUnmarshallingDynamicSchemaHandlingKind = AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> object: ...
    def unmarshalVariant(self, aText: str, aIdentity: object, aRegistry: object,
                         aDynamicSchemaHandlingKind: AInUnmarshallingDynamicSchemaHandlingKind = AInUnmarshallingDynamicSchemaHandlingKind.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> object: ...
