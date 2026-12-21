from __future__ import annotations

from collections.abc import Sequence
from dataclasses import dataclass
from typing import final
from .aii_name_component_value import AIiNameComponentValue


@final
@dataclass(frozen=True)
class AIcdMultipleNameComponentValue(AIiNameComponentValue, abstract=False):
    """An immutable, ordered sequence of strings, including zero or one item."""
    values: tuple[str, ...]

    def __post_init__(self):
        if not isinstance(self.values, Sequence) or isinstance(self.values, (str, bytes)):
            raise TypeError('values must be a sequence of strings')
        values = tuple(self.values)
        if not all(isinstance(value, str) for value in values):
            raise TypeError('values must contain only strings')
        object.__setattr__(self, 'values', values)

    def getValues(self) -> tuple[str, ...]:
        return self.values
