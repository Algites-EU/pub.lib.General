from __future__ import annotations

from dataclasses import dataclass
from typing import final
from .aii_name_component_value import AIiNameComponentValue


@final
@dataclass(frozen=True)
class AIcdSingleNameComponentValue(AIiNameComponentValue, abstract=False):
    """One immutable string value."""
    value: str

    def __post_init__(self):
        if not isinstance(self.value, str):
            raise TypeError('value must be a string')

    def getValue(self) -> str:
        return self.value
