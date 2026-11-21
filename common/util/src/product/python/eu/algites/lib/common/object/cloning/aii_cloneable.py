"""Public shallow cloning contract matching Java AIiCloneable."""
from __future__ import annotations
from typing import Generic, TypeVar
T = TypeVar('T')

class AIiCloneable(Generic[T]):
    """Clone with a separate mutable object but shared contained references."""

    def clone(self) -> T:
        """Return a shallow clone of precisely the same concrete type."""
        raise NotImplementedError
