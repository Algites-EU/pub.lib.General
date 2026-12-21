"""Semantic-path assignment independent of CLI argument processing."""
from collections.abc import Mapping
from typing import Protocol
from .aii_sdo_property_path_assignment import AIiSdoPropertyPathAssignment


class AIiSdoPropertyPathValueAssigner(Protocol):
    def assign(self, aPath: str, aAssignment: AIiSdoPropertyPathAssignment) -> None: ...
    def assignAll(self, aAssignments: Mapping[str, AIiSdoPropertyPathAssignment]) -> None: ...
