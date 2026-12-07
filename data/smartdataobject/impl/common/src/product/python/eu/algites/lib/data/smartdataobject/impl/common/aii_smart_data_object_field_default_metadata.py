"""Resolved field default metadata; a descriptor may contain an explicit None."""
from typing import Protocol, Any
from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind

class AIiSmartDataObjectFieldDefaultMetadata(Protocol):
    def getKind(self) -> AInDataObjectFieldDefaultKind: ...
    def getValue(self) -> Any: ...
