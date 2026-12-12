"""Policy-directed merge from a graph clone."""
from typing import Generic, TypeVar
S = TypeVar('S'); P = TypeVar('P')
class AIiDeeplyMergeable(Generic[S, P]):
    def mergeFromDeepCloneOf(self, source: S, policy: P) -> None:
        raise NotImplementedError
