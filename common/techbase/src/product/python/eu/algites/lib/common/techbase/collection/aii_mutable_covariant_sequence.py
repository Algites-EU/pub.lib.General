"""Algites covariant mutable sequence contract (Python-specific)."""
from collections.abc import MutableSequence
from typing import Generic, TypeVar

from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

T_co = TypeVar('T_co', covariant=True)


# Deliberate exception to standard mutable-collection invariance. Keep every
# inherited method and mixin from the ABC, including its precise item types.
# Only this boundary suppresses the variance-of-parent diagnostic (older mypy
# versions report it as misc). No mutation or generated getter is unchecked.
class AIiMutableCovariantSequence(MutableSequence[T_co], Generic[T_co], metaclass=AIcAbstractInterfaceMeta, abstract=True):  # type: ignore[type-var,misc]
    """Mutable sequence whose declared item type is covariant by Algites policy.

    Callers that widen a reference must ensure subsequent writes are compatible
    with the actual collection. This does not add runtime item-type enforcement.
    """
