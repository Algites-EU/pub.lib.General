"""Weak listener collection, with identity-based duplicate suppression."""
from __future__ import annotations
import weakref
from threading import local
from typing import Generic, TypeVar
from .aii_change_event import AIiChangeEvent
from .aii_change_listener import AIiChangeListener

CE = TypeVar('CE', bound=AIiChangeEvent)

class AIcWeakChangeListeners(Generic[CE]):
    _notification_context = local()

    @classmethod
    def requireMutationAllowed(cls) -> None:
        if getattr(cls._notification_context, 'depth', 0):
            raise RuntimeError('Mutation during change listener notification')

    def _notify(self, event: CE, before: bool) -> None:
        ctx = self._notification_context
        depth = getattr(ctx, 'depth', 0)
        ctx.depth = depth + 1
        try:
            for listener in self._live():
                if before:
                    listener.beforeChange(event)
                else:
                    listener.afterChange(event)
        finally:
            if depth:
                ctx.depth = depth
            else:
                del ctx.depth

    def __init__(self) -> None:
        self._refs: list[weakref.ReferenceType] = []

    def _live(self):
        self._refs = [ref for ref in self._refs if ref() is not None]
        return [ref() for ref in self._refs]

    def addChangeListener(self, aListener: AIiChangeListener[CE]) -> None:
        if aListener is None:
            raise ValueError('listener must not be None')
        if not any(item is aListener for item in self._live()):
            self._refs.append(weakref.ref(aListener))

    def removeChangeListener(self, aListener: AIiChangeListener[CE]) -> None:
        self._live()
        self._refs = [ref for ref in self._refs if ref() is not aListener]

    def beforeChange(self, event: CE) -> None:
        self._notify(event, True)

    def afterChange(self, event: CE) -> None:
        self._notify(event, False)
