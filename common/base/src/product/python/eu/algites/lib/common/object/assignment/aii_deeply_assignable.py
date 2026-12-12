"""Assign from an independent deep copy."""
from typing import Generic, TypeVar
S = TypeVar('S')
class AIiDeeplyAssignable(Generic[S]):
    def assignFromDeepCloneOf(self, source: S) -> None:
        raise NotImplementedError
