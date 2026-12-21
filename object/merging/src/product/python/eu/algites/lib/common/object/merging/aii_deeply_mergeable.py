"""Policy-directed merge from a graph clone."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Generic, TypeVar
S = TypeVar('S'); P = TypeVar('P')
class AIiDeeplyMergeable(Generic[S, P], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def mergeFromDeepCloneOf(self, source: S, policy: P) -> None:
        raise NotImplementedError
