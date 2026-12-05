"""Prepared non-transactional change: validation, raw commit and subsequent notification."""
from __future__ import annotations
from collections.abc import Callable
from .aii_prepared_change import AIiPreparedChange

class AIcPreparedChange(AIiPreparedChange):
    def __init__(self, before: Callable[[], None], commit: Callable[[], None],
                 after: Callable[[], None]) -> None:
        self._before, self._commit, self._after = before, commit, after
        self._state = 0

    def beforeChange(self) -> None:
        if self._state != 0:
            raise RuntimeError('Change already approved or committed')
        self._before()
        self._state = 1

    def commitWithoutValidation(self) -> None:
        if self._state != 1:
            raise RuntimeError('Change has not passed beforeChange')
        self._state = 2
        self._commit()

    def afterChange(self) -> None:
        if self._state != 2:
            raise RuntimeError('Change was not committed')
        self._state = 3
        self._after()
