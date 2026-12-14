"""JSON wire metadata for a getter or CHOICE alternative."""

from typing import TypeVar

_T = TypeVar("_T")
from dataclasses import dataclass


@dataclass(frozen=True, slots=True)
class AIaDataObjectFieldJsonSchema:
    embedded: bool = False

    def __call__(self, target: _T) -> _T:
        setattr(target, '__json_field_schema__', self)
        return target
