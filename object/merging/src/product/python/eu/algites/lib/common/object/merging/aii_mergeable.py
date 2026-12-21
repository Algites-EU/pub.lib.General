"""Policy-directed shallow recursive merge."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Generic, TypeVar
S = TypeVar('S'); P = TypeVar('P')
class AIiMergeable(Generic[S, P], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def mergeReferencesFrom(self, source: S, policy: P) -> None:
        raise NotImplementedError
