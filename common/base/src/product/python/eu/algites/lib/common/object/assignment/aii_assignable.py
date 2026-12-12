"""Shallow assignment capability."""
from typing import Generic, TypeVar
S = TypeVar('S')
class AIiAssignable(Generic[S]):
    def assignReferencesFrom(self, source: S) -> None:
        raise NotImplementedError
