"""Weak listener collection, with identity-based duplicate suppression."""
from __future__ import annotations
import weakref
from threading import local
from typing import Generic, TypeVar
from .aii_change_event import AIiChangeEvent
from .aii_change_listener import AIiChangeListener
from .aix_change_rejected_exception import AIxChangeRejectedException
from .aix_change_notification_exception import AIxChangeNotificationException

CE = TypeVar('CE', bound=AIiChangeEvent)

class AIcChangeListenersManager(Generic[CE]):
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
            failures: list[Exception] = []
            for listener in self._live():
                try:
                    if before:
                        listener.beforeChange(event)
                    else:
                        listener.afterChange(event)
                except Exception as error:
                    if before:
                        if isinstance(error, AIxChangeRejectedException):
                            raise
                        if isinstance(error, RuntimeError) and not isinstance(error, ValueError):
                            raise
                        raise AIxChangeRejectedException(str(error) or 'Change rejected by beforeChange listener') from error
                    failures.append(error)
            if failures:
                raise AIxChangeNotificationException(
                    'One or more afterChange listeners failed; mutation was already committed', failures)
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
