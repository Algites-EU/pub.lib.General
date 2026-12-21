"""A live, non-mutable bounded list view.

Elements are not recursively frozen. Use the SDO-specific wrapper when nested
mutable data objects must be exposed only through their read-only proxies.
"""
from __future__ import annotations
from collections.abc import Callable
from typing import Generic, TypeVar
from .aii_bounded_list import AInBoundsMutationPolicy, AIcdBoundedListValidationIssue,  AIiBoundedList

T = TypeVar('T')


class AIcReadOnlyBoundedList(AIiBoundedList[T], Generic[T]):
    """Read-only view of a bounded list, reflecting writes through its delegate."""

    def __init__(self, aDelegate: AIiBoundedList[T] | Callable[[], AIiBoundedList[T]]):
        """Wrap a list or a side-effect-free supplier of its current value."""
        if aDelegate is None:
            raise TypeError('aDelegate cannot be None')
        self._delegate_source = aDelegate if callable(aDelegate) else lambda: aDelegate

    @property
    def _delegate(self):
        """Resolve the current non-null list without changing the owner state.

        A supplier permits a formerly unset SDO field to be assigned or replaced
        while existing read-only views continue showing its current contents.
        """
        value = self._delegate_source()
        if value is None:
            raise RuntimeError('Current read-only list delegate is unavailable')
        return value

    def isReadOnly(self) -> bool:
        """Return true because mutation of this wrapper is prohibited."""
        return True

    def __len__(self) -> int:
        """Return the current delegate length."""
        return len(self._delegate)

    def __getitem__(self, index):
        """Retrieve a delegate element or slice without changing its state."""
        return self._delegate[index]

    def __iter__(self):
        """Iterate over the elements of the live delegate."""
        return iter(self._delegate)

    def _reject(self):
        """Raise the standard Python mutation rejection error."""
        raise TypeError('Read-only bounded list')

    def __setitem__(self, index, value):
        """Reject every item replacement, including slice assignment."""
        self._reject()

    def __delitem__(self, index):
        """Reject every item deletion."""
        self._reject()

    def insert(self, index: int, value: T) -> None:
        """Reject insertion."""
        self._reject()

    def getMinSize(self) -> int | None:
        """Return the delegate's inclusive minimum cardinality."""
        return self._delegate.getMinSize()

    def getMaxSize(self) -> int | None:
        """Return the delegate's inclusive maximum cardinality."""
        return self._delegate.getMaxSize()

    def getMutationPolicy(self) -> AInBoundsMutationPolicy:
        """Return the cardinality policy without granting write access."""
        return self._delegate.getMutationPolicy()

    def modifyAtomically(self, aChange: Callable[[list[T]], object]) -> None:
        """Reject transactional modification, including a no-op callback."""
        self._reject()

    def isValid(self) -> bool:
        """Return the current delegate validation result."""
        return self._delegate.isValid()

    def getValidationIssues(self) -> list[AIcdBoundedListValidationIssue]:
        """Return a detached list of current delegate validation issues."""
        return list(self._delegate.getValidationIssues())

    def get(self, index: int) -> T:
        """Retrieve a member using the Java-style list API."""
        return self[index]

    def set(self, *args):
        """Reject a Java-style replacement."""
        self._reject()

    def add(self, *args):
        """Reject a Java-style insertion."""
        self._reject()

    def addAll(self, *args):
        """Reject a Java-style bulk insertion."""
        self._reject()

    def clear(self):
        """Reject clearing, including when already empty."""
        self._reject()

    def pop(self, *args):
        """Reject deletion through list pop."""
        self._reject()

    def remove(self, *args):
        """Reject deletion of an element."""
        self._reject()

    def extend(self, *args):
        """Reject bulk insertion."""
        self._reject()

    def append(self, *args):
        """Reject insertion at the end of the list."""
        self._reject()

    def reverse(self):
        """Reject in-place reordering."""
        self._reject()

    def __iadd__(self, values):
        """Reject augmented assignment."""
        self._reject()
