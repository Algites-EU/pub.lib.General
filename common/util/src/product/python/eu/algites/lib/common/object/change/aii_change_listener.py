"""Contravariant, two-phase change observer."""
from typing import Generic, TypeVar
from .aii_change_event import AIiChangeEvent

CE = TypeVar('CE', bound=AIiChangeEvent, contravariant=True)

class AIiChangeListener(Generic[CE]):
    def beforeChange(self, aEvent: CE) -> None:
        raise NotImplementedError

    def afterChange(self, aEvent: CE) -> None:
        raise NotImplementedError
