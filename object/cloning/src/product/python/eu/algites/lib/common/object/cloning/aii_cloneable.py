"""Public shallow cloning contract matching Java AIiCloneable."""
from __future__ import annotations
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Generic, TypeVar
T = TypeVar('T')

class AIiCloneable(Generic[T], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Clone with a separate mutable object but shared contained references."""

    def clone(self) -> T:
        """Return a shallow clone of precisely the same concrete type."""
        raise NotImplementedError
