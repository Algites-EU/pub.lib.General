"""JSON wire metadata for a getter or CHOICE alternative."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry

from typing import TypeVar

_T = TypeVar("_T")
from dataclasses import dataclass


@dataclass(frozen=True, slots=True)
class AIaDataObjectFieldJsonSchema:
    embedded: bool = False

    def __call__(self, target: _T) -> _T:
        AIsAnnotationRegistry.registerAnnotation(target, self)
        return target
