"""Live, non-mutable projection of a bounded set."""
from __future__ import annotations
from .aii_bounded_set import AIcdBoundedListValidationIssue,  AIiBoundedSet
from typing import TypeVar
from collections.abc import Callable

T = TypeVar("T")
from .aic_bounded_set import AIcBoundedSet

class AIcReadOnlyBoundedSet(AIiBoundedSet[T]):
    def __init__(self, source, project=lambda value: value):
        self._source, self._project = source, project
    def __len__(self): return len(self._source)
    def __iter__(self): return (self._project(value) for value in self._source)
    def __contains__(self, value): return any(item == value for item in self)
    def isReadOnly(self): return True
    def getMinSize(self): return self._source.getMinSize()
    def getMaxSize(self): return self._source.getMaxSize()
    def getMutationPolicy(self): return self._source.getMutationPolicy()
    def isValid(self) -> bool: return self._source.isValid()
    def getValidationIssues(self) -> list[AIcdBoundedListValidationIssue]: return self._source.getValidationIssues()
    def _reject(self, *args, **kwargs): raise TypeError("Read-only bounded set")
    add = discard = clear = remove = pop = addAll = removeAll = retainAll = update = _reject
    __ior__ = __iand__ = __isub__ = __ixor__ = _reject
    def modifyAtomically(self, aChange: Callable[[AIiBoundedSet[T]], object]) -> None: self._reject()
    @classmethod
    def _from_iterable(cls, values):
        result = AIcBoundedSet()
        result.addAll(values)
        return result
