"""Schema-independent field constraints for object data."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry

from typing import TypeVar

_T = TypeVar("_T")
from dataclasses import dataclass

@dataclass(frozen=True, slots=True)
class AIaDataObjectFieldObjectConstraints:
    """Object restrictions, not raw presence or default substitution."""
    min_properties: int = -1  # minimum number of properties; -1 disables
    max_properties: int = -1  # maximum number of properties; -1 disables

    def __call__(self, getter: _T) -> _T:
        """Attach constraints to a getter without wrapping the original method."""
        AIsAnnotationRegistry.registerAnnotation(getter, self)
        return getter
