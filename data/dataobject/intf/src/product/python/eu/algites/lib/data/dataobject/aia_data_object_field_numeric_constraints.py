"""Schema-independent field constraints for numeric data."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry

from typing import TypeVar

_T = TypeVar("_T")
from dataclasses import dataclass

@dataclass(frozen=True, slots=True)
class AIaDataObjectFieldNumericConstraints:
    """Numeric restrictions, not raw presence or default substitution."""
    minimum: str = ''  # inclusive decimal lower bound; empty disables
    maximum: str = ''  # inclusive decimal upper bound; empty disables
    exclusive_minimum: bool = False  # exclude the lower bound
    exclusive_maximum: bool = False  # exclude the upper bound
    multiple_of: str = ''  # positive decimal factor; empty disables
    format: str = ''  # declared schema format identifier; empty when absent

    def __call__(self, getter: _T) -> _T:
        """Attach constraints to a getter without wrapping the original method."""
        AIsAnnotationRegistry.registerAnnotation(getter, self)
        return getter
