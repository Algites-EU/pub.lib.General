from __future__ import annotations

from eu.algites.lib.naming.convention.aii_name_component_value import AIiNameComponentValue

from dataclasses import dataclass
from typing import Mapping
from types import MappingProxyType


@dataclass(frozen=True, slots=True)
class AIcdNameMatch:
    """One unambiguously recognized filename, with captured name variables."""

    convention_name: str
    variables: Mapping[str, AIiNameComponentValue]

    def __post_init__(self):
        object.__setattr__(self, "variables", MappingProxyType(dict(self.variables)))
