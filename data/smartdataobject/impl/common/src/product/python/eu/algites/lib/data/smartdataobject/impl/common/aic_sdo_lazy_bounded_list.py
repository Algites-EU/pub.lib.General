"""Field-bound writable SDO list that materializes storage on first effective write.

The returned list is a live view of its owner's current field. Merely requesting
it or reading its members does not change the raw presence of that field.
"""
from __future__ import annotations
from collections.abc import Callable
from eu.algites.lib.common.list.ain_bounds_mutation_policy import AInBoundsMutationPolicy
from eu.algites.lib.common.list.aicd_bounded_list_validation_issue import AIcdBoundedListValidationIssue
from typing import Any

from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList, T


class AIcSdoLazyBoundedList(AIcBoundedList[T]):
    """Writable SDO field view with transactional first-write attachment.

    Existing list values are modified through their current list instance.
    When the raw field is absent, mutations occur on a detached, validated
    candidate and the candidate is installed only if its contents changed.
    The view follows later field replacement or unsetting by its owner.
    """

    def __init__(self, aOwner: Any, aFieldName: str):
        """Bind this view to a schema-declared collection field.

        Args:
            aOwner: Owning SmartDataObject with raw-field access.
            aFieldName: Semantic collection field name.
        """
        self._owner = aOwner
        self._field_name = aFieldName
        self._prototype = aOwner._newCollectionField(aFieldName, False)
        super().__init__(self._prototype.getMinSize(), self._prototype.getMaxSize(),
                         self._prototype.getMutationPolicy())

    def _current(self):
        """Return the current storage without attaching missing fields.

        Raises:
            TypeError: When the raw field is no longer a writable bounded list.
        """
        from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
        current = self._owner._sdo_values.get(self._field_name, self._prototype)
        if not isinstance(current, AIiBoundedList) or current is self:
            raise TypeError('Collection field no longer contains a writable bounded list: '
                            + self._field_name)
        return current

    def __len__(self):
        """Read current collection size without materializing the field."""
        return len(self._current())

    def __getitem__(self, index):
        """Read an item or slice from the currently assigned collection."""
        return self._current()[index]

    def __iter__(self):
        """Iterate over the currently assigned collection without storing it."""
        return iter(self._current())

    def getMinSize(self) -> int | None:
        """Return the current collection's declared minimum cardinality."""
        return self._current().getMinSize()

    def getMaxSize(self) -> int | None:
        """Return the current collection's declared maximum cardinality."""
        return self._current().getMaxSize()

    def getMutationPolicy(self) -> AInBoundsMutationPolicy:
        """Return the current bounds-mutation policy."""
        return self._current().getMutationPolicy()

    def modifyAtomically(self, aChange: Callable[[list[T]], object]) -> None:
        """Commit a validated mutation, attaching an absent field only on change.

        Args:
            aChange: Callback changing a detached candidate list. Exceptions
                leave the raw field absent or its existing value unchanged.
        """
        if self._field_name in self._owner._sdo_values:
            self._current().modifyAtomically(aChange)
            return
        candidate = self._owner._newCollectionField(self._field_name, False)
        candidate.modifyAtomically(aChange)
        if len(candidate):
            self._owner.set_RawField(self._field_name, candidate)

    def isValid(self) -> bool:
        """Report validity of the current, possibly virtual collection."""
        return self._current().isValid()

    def getValidationIssues(self) -> list[AIcdBoundedListValidationIssue]:
        """Return issues for the current field value without attaching it."""
        return self._current().getValidationIssues()

    def __repr__(self) -> str:
        """Display the current list view, without triggering field attachment."""
        return f'AIcSdoLazyBoundedList({self._field_name!r}, {list(self)!r})'
