from __future__ import annotations
from eu.algites.lib.common.set.aix_duplicate_set_item_exception import AIxDuplicateSetItemException
from typing import Self
from collections.abc import Set
from eu.algites.lib.common.object.change.aic_change_listeners_manager import AIcChangeListenersManager
from eu.algites.lib.common.list.aicd_list_change_event import AIcdListChangeEvent

class _SetEventBridge:
    def __init__(self, owner): self.owner = owner
    def _translate(self, event):
        return AIcdListChangeEvent(self.owner, event.getOldValues(), event.getNewValues())
    def beforeChange(self, event): self.owner._listeners.beforeChange(self._translate(event))
    def afterChange(self, event): self.owner._listeners.afterChange(self._translate(event))
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.object.cloning.aii_deep_clone_context import AIiDeepCloneContext
from eu.algites.lib.common.object.cloning.aii_deeply_cloneable import AIiDeeplyCloneable
from eu.algites.lib.common.object.cloning.ais_deep_clone_utils import AIsDeepCloneUtils
from .aii_bounded_set import AIcdBoundedListValidationIssue,  AIiBoundedSet
from typing import TypeVar
from collections.abc import Callable

T = TypeVar("T")

class AIcBoundedSet(AIiBoundedSet[T], AIiDeeplyCloneable["AIcBoundedSet[T]"]):
    """List-backed set; elements must retain distinct equality while stored.

    Like Python's mutable built-in set, this collection is unhashable.
    """
    def __init__(self, *args, **kwargs):
        self._delegate = AIcBoundedList(*args, **kwargs)
        self._initialize_listeners()
    def _initialize_listeners(self):
        self._listeners = AIcChangeListenersManager()
        self._bridge = _SetEventBridge(self)
        self._delegate.addChangeListener(self._bridge)

    def __len__(self): return len(self._delegate)
    def __iter__(self): return iter(self._delegate)
    def __contains__(self, value): return value in self._delegate
    def __eq__(self, other):
        if not isinstance(other, Set): return NotImplemented
        return len(self) == len(other) and all(any(v == w for w in other) for v in self)
    __hash__ = None

    def add(self, value):
        if value in self: return False
        self._delegate.append(value)
        return True

    def discard(self, value):
        if value in self: self._delegate.remove(value)

    def addAll(self, values):
        candidate = list(self)
        for value in values:
            if value not in candidate: candidate.append(value)
        if len(candidate) == len(self): return False
        self._delegate.modifyAtomically(lambda items: items.__setitem__(slice(None), candidate))
        return True

    def update(self, *values):
        self.addAll(v for group in values for v in group)

    def clear(self): self._delegate.clear()
    def removeAll(self, values):
        values = list(values)
        return self.removeIf(lambda v: v in values)
    def retainAll(self, values):
        values = list(values)
        return self.removeIf(lambda v: v not in values)
    def removeIf(self, predicate):
        candidate = [v for v in self if not predicate(v)]
        if len(candidate) == len(self): return False
        self._delegate.modifyAtomically(lambda items: items.__setitem__(slice(None), candidate))
        return True
    def __ior__(self, other):
        self.addAll(other)
        return self
    def __isub__(self, other):
        self.removeAll(other)
        return self
    def __iand__(self, other):
        self.retainAll(other)
        return self
    def __ixor__(self, other):
        other = list(other)
        self.modifyAtomically(lambda candidate: (candidate.removeAll(other),
            candidate.addAll(v for v in other if v not in self)))
        return self
    @classmethod
    def _from_iterable(cls, values):
        result = cls()
        result.addAll(values)
        return result
    def getMinSize(self): return self._delegate.getMinSize()
    def getMaxSize(self): return self._delegate.getMaxSize()
    def getMutationPolicy(self): return self._delegate.getMutationPolicy()
    def isValid(self) -> bool: return self._delegate.isValid()
    def getValidationIssues(self) -> list[AIcdBoundedListValidationIssue]: return self._delegate.getValidationIssues()
    def addChangeListener(self, listener): self._listeners.addChangeListener(listener)
    def removeChangeListener(self, listener): self._listeners.removeChangeListener(listener)
    def modifyAtomically(self, aChange: Callable[[AIiBoundedSet[T]], object]) -> None:
        candidate = AIcBoundedSet()
        candidate.addAll(self)
        aChange(candidate)
        self._delegate.modifyAtomically(lambda items: items.__setitem__(slice(None), list(candidate)))
    def prepareAtomicReplacement(self, values, equivalent=None):
        values = list(values)
        equal = equivalent or (lambda left, right: left == right)
        for i, value in enumerate(values):
            if any(equal(value, other) for other in values[:i]):
                raise AIxDuplicateSetItemException(value)
        return self._delegate.prepareAtomicReplacement(values)
    def clone(self) -> Self:
        cloned = object.__new__(type(self))
        cloned._delegate = self._delegate.clone()
        cloned._initialize_listeners()
        return AIsDeepCloneUtils.checkedClone(self, cloned)
    def deepCloneWithContext(self, aContext: AIiDeepCloneContext) -> Self:
        existing = AIsDeepCloneUtils.findClone(self, aContext)
        if existing is not None: return existing
        cloned = self.clone()
        AIsDeepCloneUtils.registerClone(self, cloned, aContext)
        cloned._delegate = AIsDeepCloneUtils.deepCloneValue(self._delegate, aContext)
        cloned._initialize_listeners()
        return cloned
