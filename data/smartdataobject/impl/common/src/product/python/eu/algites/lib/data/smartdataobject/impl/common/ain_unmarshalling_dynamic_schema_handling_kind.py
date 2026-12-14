"""Binding visibility during one unmarshalling operation."""
from enum import Enum

class AInUnmarshallingDynamicSchemaHandlingKind(Enum):
    SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION = 'schema_binding_per_unmarshalling_operation'
    SCHEMA_BINDING_ALWAYS_FRESH = 'schema_binding_always_fresh'

    def selectRegistry(self, aRegistry):
        if aRegistry is None: raise TypeError('Registry required')
        if self is self.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION:
            return getattr(aRegistry, "snapshot", lambda: aRegistry)()
        return aRegistry
