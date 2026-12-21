"""Field-bound indexed SDO list with transactional first-write attachment.

An absent collection remains absent while callers inspect its contents or maps.
Successful modifications attach a fully validated multi-mapped candidate; failed
and no-op mutations leave raw field presence unchanged. All ordinary list and
key-map reads follow subsequent field replacement.
"""
from __future__ import annotations

from eu.algites.lib.common.techbase.collection.aii_mutable_covariant_sequence import AIiMutableCovariantSequence
from collections.abc import Callable, Iterator, MutableMapping
from eu.algites.lib.common.list.ain_bounds_mutation_policy import AInBoundsMutationPolicy
from eu.algites.lib.common.list.aicd_bounded_list_validation_issue import AIcdBoundedListValidationIssue
from typing import Any, TypeVar

from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList, K
from eu.algites.lib.common.list.aii_key_definition import AIiKeyDefinition

V = TypeVar('V')


class _SdoLiveKeyMap(MutableMapping[K, tuple[V, ...]]):
    """Deletion-only index map resolving the owning SDO field on each access."""

    def __init__(self, owner: AIcSdoLazyMultiMappedList[V], key_id: str | None):
        """Create a key view; None identifies the sole registered key map."""
        self._owner = owner
        self._key_id = key_id

    def _source(self) -> MutableMapping[K, tuple[V, ...]]:
        """Resolve the current index while preserving its original key identities."""
        current = self._owner._current()
        if self._key_id is None:
            return current.get_one_key_map()
        return current.map_by_key_id(self._key_id)

    def __getitem__(self, key: K) -> tuple[V, ...]:
        """Return the current immutable value group for a key."""
        return self._source()[key]

    def __iter__(self) -> Iterator[K]:
        """Iterate over an independent snapshot of the currently indexed keys."""
        return iter(tuple(self._source()))

    def __len__(self) -> int:
        """Return the current number of key groups."""
        return len(self._source())

    def __setitem__(self, key: K, value: tuple[V, ...]) -> None:
        """Reject map insertion; insert values through the owning list."""
        raise TypeError('Indexed map insertion is not supported')

    def __delitem__(self, key: K) -> None:
        """Remove a key group only if a real indexed list is attached."""
        if not self._owner._present():
            raise KeyError(key)
        del self._source()[key]

    def clear(self) -> None:
        """Clear indexed groups without creating an absent field."""
        if self._owner._present():
            self._source().clear()


class _SdoDeferredSubList(AIiMutableCovariantSequence[V]):
    """Initially empty membership view attached to the first inserted entry.

    A sublist obtained from an absent indexed field has no members. Its first
    insertion creates the field and binds to the underlying indexed list's
    tracked-membership sublist, retaining normal membership behavior thereafter.
    """

    def __init__(self, owner: AIcSdoLazyMultiMappedList[V], hint: int):
        """Retain the insertion hint until the first committed insertion."""
        self._owner = owner
        self._hint = hint
        self._bound: AIiMutableCovariantSequence[V] | None = None

    def __len__(self) -> int:
        """Count members, zero before a successful first insertion."""
        return len(self._bound) if self._bound is not None else 0

    def __getitem__(self, index):
        """Read members of the committed membership view."""
        return (self._bound if self._bound is not None else [])[index]

    def __setitem__(self, index, value):
        """Replace a member; an empty deferred view has no valid index."""
        if self._bound is None:
            raise IndexError('Deferred sublist has no members')
        self._bound[index] = value

    def __delitem__(self, index):
        """Remove a member; never attach storage for an absent member."""
        if self._bound is None:
            raise IndexError('Deferred sublist has no members')
        del self._bound[index]

    def insert(self, index: int, value: V) -> None:
        """Atomically attach a first member, then use real indexed membership."""
        if self._bound is not None:
            self._bound.insert(index, value)
            return
        self._owner.insert(self._hint, value)
        self._bound = self._owner._current().sub_list(self._hint, self._hint + 1)


class AIcSdoLazyMultiMappedList(AIiMultiMappedList[V]):
    """Writable indexed SDO field view with absent-field lazy publication.

    It provides the standard Java-style as well as Python list operations and
    preserves stable map view instances for each registered index-definition
    identity. The object is live, not a snapshot or a concurrency primitive.

    Args:
        aOwner: Owning SDO exposing non-mutating raw-field state and validated setters.
        aFieldName: Semantic name of its indexed collection field.
    """

    def __init__(self, aOwner: Any, aFieldName: str):
        """Bind the indexed view without creating the owner's raw value."""
        self._owner = aOwner
        self._field_name = aFieldName
        self._prototype = aOwner._newCollectionField(aFieldName, True)
        self._maps: dict[int, _SdoLiveKeyMap] = {}
        self._sole_map: _SdoLiveKeyMap | None = None

    def _present(self) -> bool:
        """Test actual raw presence, including explicit None and EMPTY states."""
        return self._field_name in self._owner._sdo_values

    def _current(self) -> AIiMultiMappedList[V]:
        """Resolve the current indexed value without attaching missing fields.

        Raises:
            TypeError: If the field was explicitly replaced by a non-indexed value.
        """
        current = self._owner._sdo_values.get(self._field_name, self._prototype)
        if not isinstance(current, AIiMultiMappedList) or current is self:
            raise TypeError('Field no longer contains a writable indexed list: ' + self._field_name)
        return current

    def __len__(self) -> int:
        """Read current collection size without materializing raw storage."""
        return len(self._current())

    def __getitem__(self, index):
        """Read a value or slice from the currently attached list or prototype."""
        return self._current()[index]

    def __iter__(self):
        """Iterate over the current list without assigning it to the owner."""
        return iter(self._current())

    def modifyAtomically(self, aChange: Callable[[list[V]], object]) -> None:
        """Validate a detached first-write candidate and attach it if nonempty.

        Args:
            aChange: Callback to edit the proposed list; exceptions abort publication.
        """
        if aChange is None:
            raise ValueError('Change callback is required')
        if self._present():
            self._current().modifyAtomically(aChange)
            return
        candidate = self._owner._newCollectionField(self._field_name, True)
        candidate.modifyAtomically(aChange)
        if len(candidate):
            self._owner.set_RawField(self._field_name, candidate)

    def __setitem__(self, index, value) -> None:
        """Set an indexed member via one validated transaction."""
        def apply(values: list[V]):
            """Replace one member in a candidate sequence."""
            values[index] = value
        self.modifyAtomically(apply)

    def __delitem__(self, index) -> None:
        """Delete an indexed member via one validated transaction."""
        def apply(values: list[V]):
            """Remove an indexed item or slice from a candidate sequence."""
            del values[index]
        self.modifyAtomically(apply)

    def insert(self, index: int, value: V) -> None:
        """Insert a validated member, attaching storage on first insertion."""
        self.modifyAtomically(lambda values: values.insert(index, value))

    def clear(self) -> None:
        """Clear the current list without creating an absent field."""
        self.modifyAtomically(list.clear)

    def getMinSize(self) -> int | None:
        """Return the current collection's minimum cardinality."""
        return self._current().getMinSize()

    def getMaxSize(self) -> int | None:
        """Return the current collection's maximum cardinality."""
        return self._current().getMaxSize()

    def getMutationPolicy(self) -> AInBoundsMutationPolicy:
        """Return the current collection's bounds-mutation policy."""
        return self._current().getMutationPolicy()

    def isValid(self) -> bool:
        """Report cardinality validity of the current list."""
        return self._current().isValid()

    def getValidationIssues(self) -> list[AIcdBoundedListValidationIssue]:
        """Return current indexed-list cardinality violations."""
        return self._current().getValidationIssues()

    def key_definition(self, identifier: str) -> AIiKeyDefinition[V, object] | None:
        """Resolve the exact key definition from the current indexed list."""
        return self._current().key_definition(identifier)

    def get_key_count(self) -> int:
        """Return the current number of registered key definitions."""
        return self._current().get_key_count()

    def is_dynamic_key_defs_list(self) -> bool:
        """Report whether this index's definitions may be modified."""
        return self._current().is_dynamic_key_defs_list()

    def map_by_key_type(self, definition: AIiKeyDefinition[V, K]) -> MutableMapping[K, tuple[V, ...]]:
        """Return a cached live indexed map for the exact registered definition.

        Raises:
            ValueError: If the supplied definition is not registered.
        """
        self._current().map_by_key_type(definition)
        token = id(definition)
        if token not in self._maps:
            self._maps[token] = _SdoLiveKeyMap(self, definition.id)
        return self._maps[token]

    def get_one_key_map(self) -> MutableMapping[object, tuple[V, ...]]:
        """Return a stable wrapper of the current sole registered key map."""
        self._current().get_one_key_map()
        if self._sole_map is None:
            self._sole_map = _SdoLiveKeyMap(self, None)
        return self._sole_map

    def add_key_definition(self, definition: AIiKeyDefinition[V, object]) -> None:
        """Attach an absent field when a key definition was actually registered."""
        if self._present():
            self._current().add_key_definition(definition)
            return
        candidate = self._owner._newCollectionField(self._field_name, True)
        candidate.add_key_definition(definition)
        self._owner.set_RawField(self._field_name, candidate)

    def remove_key_definition(self, identifier: str) -> bool:
        """Remove a definition; attach only if an absent field's metadata changed."""
        if self._present():
            return self._current().remove_key_definition(identifier)
        candidate = self._owner._newCollectionField(self._field_name, True)
        if not candidate.remove_key_definition(identifier):
            return False
        self._owner.set_RawField(self._field_name, candidate)
        return True

    def clear_key_definitions(self) -> None:
        """Clear definitions, attaching only when something was removed."""
        if self._present():
            self._current().clear_key_definitions()
            return
        candidate = self._owner._newCollectionField(self._field_name, True)
        count = candidate.get_key_count()
        candidate.clear_key_definitions()
        if count:
            self._owner.set_RawField(self._field_name, candidate)

    def copy_range(self, start: int, stop: int) -> AIiMultiMappedList[V]:
        """Return a detached indexed shallow copy, leaving raw storage untouched."""
        return self._current().copy_range(start, stop)

    def sub_list(self, start: int, stop: int) -> AIiMutableCovariantSequence[V]:
        """Return a backed membership sublist; defer empty absent-field storage."""
        if self._present():
            return self._current().sub_list(start, stop)
        if start != 0 or stop != 0:
            raise IndexError('Absent indexed field only has an empty range')
        return _SdoDeferredSubList(self, 0)

    # Public Java-style aliases preserve existing cross-language API conventions.
    mapByKeyType = map_by_key_type
    keyDefinition = key_definition
    getKeyCount = get_key_count
    isDynamicKeyDefsList = is_dynamic_key_defs_list
    getOneKeyMap = get_one_key_map
    addKeyDefinition = add_key_definition
    removeKeyDefinition = remove_key_definition
    clearKeyDefinitions = clear_key_definitions
    copyRange = copy_range
    subList = sub_list
