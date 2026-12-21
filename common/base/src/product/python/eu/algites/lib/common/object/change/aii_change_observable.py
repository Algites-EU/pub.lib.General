"""Typed registration contract for change observers."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Generic, TypeVar
from .aii_change_event import AIiChangeEvent
from .aii_change_listener import AIiChangeListener

CE = TypeVar('CE', bound=AIiChangeEvent)

class AIiChangeObservable(Generic[CE], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def addChangeListener(self, aListener: AIiChangeListener[CE]) -> None:
        raise NotImplementedError

    def removeChangeListener(self, aListener: AIiChangeListener[CE]) -> None:
        raise NotImplementedError
