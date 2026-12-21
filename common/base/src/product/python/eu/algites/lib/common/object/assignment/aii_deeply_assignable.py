"""Assign from an independent deep copy."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Generic, TypeVar
S = TypeVar('S')
class AIiDeeplyAssignable(Generic[S], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def assignFromDeepCloneOf(self, source: S) -> None:
        raise NotImplementedError
