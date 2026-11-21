"""Format-independent text profile identifier and syntax code."""
from typing import Protocol

class AIiTextFormatProfile(Protocol):
    """A profile's ID is the category of its CPDiscovery string renderer."""
    def getId(self) -> str: ...
    def getFormatTypeCode(self) -> str: ...
