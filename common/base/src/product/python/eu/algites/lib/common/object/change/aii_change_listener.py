"""Contravariant, two-phase change observer."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Generic, TypeVar
from .aii_change_event import AIiChangeEvent

CE = TypeVar('CE', bound=AIiChangeEvent, contravariant=True)

class AIiChangeListener(Generic[CE], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def beforeChange(self, aEvent: CE) -> None:
        raise NotImplementedError

    def afterChange(self, aEvent: CE) -> None:
        raise NotImplementedError
