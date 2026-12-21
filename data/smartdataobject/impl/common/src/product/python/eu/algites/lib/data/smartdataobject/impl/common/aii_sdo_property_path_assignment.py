"""A direct SDO target and textual value, independent of any CLI."""
from typing import Protocol
from .aic_smart_data_object import AIcSmartDataObject


class AIiSdoPropertyPathAssignment(Protocol):
    def getTarget(self) -> AIcSmartDataObject: ...
    def getValue(self) -> str: ...
