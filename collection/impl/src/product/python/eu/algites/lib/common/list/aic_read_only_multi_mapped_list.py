"""Read-only live view over a multi-key indexed bounded list."""
from __future__ import annotations
from eu.algites.lib.common.techbase.collection.aii_mutable_covariant_sequence import AIiMutableCovariantSequence
from collections.abc import MutableMapping, Iterator
from typing import TypeVar
from .aii_key_definition import AIiKeyDefinition
V = TypeVar("V")
from .aii_multi_mapped_list import K

from .aic_read_only_bounded_list import AIcReadOnlyBoundedList
from .aii_multi_mapped_list import AIiMultiMappedList


class _ReadOnlyKeyMap(MutableMapping[K, tuple[V, ...]]):
    """Live key-map view with immutable value groups and no mutator methods."""

    def __init__(self, source):
        """Retain a source map; read operations always query its current state."""
        self._source_getter = source if callable(source) else lambda: source

    @property
    def _source(self):
        """Resolve an index after later field replacement or attachment."""
        return self._source_getter()

    def __getitem__(self, key):
        """Return a tuple of matching elements."""
        return tuple(self._source[key])

    def _reject(self, *args, **kwargs):
        raise TypeError("Read-only key map")

    __setitem__ = __delitem__ = clear = pop = popitem = setdefault = update = _reject

    def __iter__(self) -> Iterator:
        """Iterate over the current keys."""
        return iter(self._source)

    def __len__(self) -> int:
        """Return the number of currently indexed keys."""
        return len(self._source)


class _ReadOnlySequence(AIiMutableCovariantSequence[V]):
    """Live read-only slice/member view retaining its original parent membership."""

    def __init__(self, source):
        """Retain the live source without granting its mutator interface."""
        self._source = source

    def __getitem__(self, index):
        """Read an element or detached slice from the original membership view."""
        return self._source[index]

    def __len__(self):
        """Return the live membership count."""
        return len(self._source)


    def _reject(self, *args, **kwargs):
        raise TypeError("Read-only subsequence")

    __setitem__ = __delitem__ = insert = append = extend = clear = pop = remove = reverse = __iadd__ = _reject


class AIcReadOnlyMultiMappedList(AIcReadOnlyBoundedList[V], AIiMultiMappedList[V]):
    """Read-only multi-map preserving the delegate's key-definition identities."""

    def __init__(self, aDelegate: AIiMultiMappedList):
        """Create a live non-mutable view of a non-null indexed list."""
        super().__init__(aDelegate)

    def map_by_key_type(self, definition: AIiKeyDefinition[V, K]) -> MutableMapping[K, tuple[V, ...]]:
        """Get a non-modifiable live view of the requested indexed key map."""
        identifier = definition.id
        if self._delegate.key_definition(identifier) is None:
            raise ValueError(f'Unknown key definition: {identifier}')
        return _ReadOnlyKeyMap(lambda: self._delegate.map_by_key_type(
            self._delegate.key_definition(identifier)))

    def key_definition(self, identifier: str) -> AIiKeyDefinition[V, object] | None:
        """Find the original key-definition object by ID."""
        return self._delegate.key_definition(identifier)

    def get_key_count(self) -> int:
        """Return the number of currently registered key definitions."""
        return self._delegate.get_key_count()

    def is_dynamic_key_defs_list(self) -> bool:
        """Describe delegate capabilities; this wrapper remains read-only."""
        return self._delegate.is_dynamic_key_defs_list()

    def get_one_key_map(self) -> MutableMapping[object, tuple[V, ...]]:
        """Return the non-modifiable view of the only registered key map."""
        return _ReadOnlyKeyMap(lambda: self._delegate.get_one_key_map())

    def add_key_definition(self, definition: AIiKeyDefinition[V, object]) -> None:
        """Reject registering a key definition."""
        self._reject()

    def remove_key_definition(self, identifier: str) -> bool:
        """Reject removing a key definition."""
        self._reject()

    def clear_key_definitions(self) -> None:
        """Reject removing all key definitions."""
        self._reject()

    def copy_range(self, start: int, stop: int) -> AIiMultiMappedList[V]:
        """Return a read-only wrapper around a detached shallow range copy."""
        return AIcReadOnlyMultiMappedList(self._delegate.copy_range(start, stop))

    def sub_list(self, start: int, stop: int) -> AIiMutableCovariantSequence[V]:
        """Return an immutable view of an indexed membership-backed sublist."""
        return _ReadOnlySequence(self._delegate.sub_list(start, stop))
