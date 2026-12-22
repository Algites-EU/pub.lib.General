"""Captured components and registered conventions of the selected branch."""
from dataclasses import dataclass
from types import MappingProxyType
from typing import Mapping

from .aii_name_component_value import AIiNameComponentValue


@dataclass(frozen=True)
class AIcdNameParseResult:
    components: Mapping[str, AIiNameComponentValue]
    matched_convention_ids: tuple[str, ...]

    def __post_init__(self):
        object.__setattr__(self, 'components', MappingProxyType(dict(self.components)))
        object.__setattr__(self, 'matched_convention_ids', tuple(self.matched_convention_ids))
