"""Policy-directed shallow recursive merge."""
from typing import Generic, TypeVar
S = TypeVar('S'); P = TypeVar('P')
class AIiMergeable(Generic[S, P]):
    def mergeReferencesFrom(self, source: S, policy: P) -> None:
        raise NotImplementedError
