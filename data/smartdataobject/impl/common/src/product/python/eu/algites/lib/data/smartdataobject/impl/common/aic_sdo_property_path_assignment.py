"""Immutable textual assignment to a mutable SDO."""
from dataclasses import dataclass
from .aic_smart_data_object import AIcSmartDataObject


@dataclass(frozen=True)
class AIcSdoPropertyPathAssignment:
    target: AIcSmartDataObject
    value: str

    def __post_init__(self):
        if not isinstance(self.target, AIcSmartDataObject) or not isinstance(self.value, str):
            raise TypeError('Expected mutable SDO target and string value')

    def getTarget(self) -> AIcSmartDataObject:
        return self.target

    def getValue(self) -> str:
        return self.value
