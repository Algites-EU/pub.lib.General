"""Shallow assignment capability."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Generic, TypeVar
S = TypeVar('S')
class AIiAssignable(Generic[S], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def assignReferencesFrom(self, source: S) -> None:
        raise NotImplementedError
