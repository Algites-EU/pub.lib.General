"""Indexed read-only SDO list, including protected index-map values."""
from __future__ import annotations
from eu.algites.lib.common.techbase.collection.aii_mutable_covariant_sequence import AIiMutableCovariantSequence
from collections.abc import MutableMapping
from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList, K
from typing import TypeVar

V = TypeVar("V")
from eu.algites.lib.common.list.aii_key_definition import AIiKeyDefinition
from eu.algites.lib.common.list.aic_read_only_multi_mapped_list import AIcReadOnlyMultiMappedList


class _SdoReadOnlyMap(MutableMapping):
    """Read-only key map that adapts every indexed SDO value on read."""

    def _reject(self, *args, **kwargs):
        raise TypeError("Read-only SDO collection")

    __setitem__ = __delitem__ = clear = pop = popitem = setdefault = update = _reject

    def __init__(self, source):
        """Retain an underlying indexed map without granting write methods."""
        self._source = source

    def __getitem__(self, key):
        """Return immutable tuple of read-only SDO elements for a key."""
        from .aic_smart_data_object import AIcSmartDataObject
        return tuple(AIcSmartDataObject._read_only_value(v) for v in self._source[key])

    def __iter__(self):
        """Iterate over the original key space."""
        return iter(self._source)

    def __len__(self):
        """Return the current index cardinality."""
        return len(self._source)


class _SdoReadOnlySequence(AIiMutableCovariantSequence[V]):
    """Live indexed-member view that never exposes writable SDO members."""

    def _reject(self, *args, **kwargs):
        raise TypeError("Read-only SDO collection")

    __setitem__ = __delitem__ = insert = append = extend = clear = pop = remove = reverse = __iadd__ = _reject

    def __init__(self, source):
        """Retain a membership-backed source without granting mutation methods."""
        self._source = source

    def __len__(self):
        """Return the current number of members in the membership view."""
        return len(self._source)

    def __getitem__(self, index):
        """Read one member or slice using recursively read-only values."""
        from .aic_smart_data_object import AIcSmartDataObject
        value = self._source[index]
        if isinstance(index, slice):
            return tuple(AIcSmartDataObject._read_only_value(item) for item in value)
        return AIcSmartDataObject._read_only_value(value)


class AIcSdoReadOnlyMultiMappedList(AIcReadOnlyMultiMappedList[V]):
    """Live indexed SDO read-only view; no writes through keys or values."""

    def __getitem__(self, index):
        """Project an indexed SDO member (or slice) to read-only representation."""
        from .aic_smart_data_object import AIcSmartDataObject
        value = self._delegate[index]
        if isinstance(index, slice):
            return tuple(AIcSmartDataObject._read_only_value(v) for v in value)
        return AIcSmartDataObject._read_only_value(value)

    def __iter__(self):
        """Iterate over only read-only values."""
        for index in range(len(self)):
            yield self[index]

    def map_by_key_type(self, definition: AIiKeyDefinition[V, K]) -> MutableMapping[K, tuple[V, ...]]:
        """Return non-mutable indexed map with deeply projected SDO values."""
        return _SdoReadOnlyMap(self._delegate.map_by_key_type(definition))

    def get_one_key_map(self) -> MutableMapping[object, tuple[V, ...]]:
        """Return the only key map with protected values."""
        return _SdoReadOnlyMap(self._delegate.get_one_key_map())

    def copy_range(self, start: int, stop: int) -> AIiMultiMappedList[V]:
        """Return a read-only SDO-aware wrapper of a detached range copy."""
        return AIcSdoReadOnlyMultiMappedList(self._delegate.copy_range(start, stop))

    def sub_list(self, start: int, stop: int) -> AIiMutableCovariantSequence[V]:
        """Return a live membership sublist with SDO elements proxy-projected."""
        return _SdoReadOnlySequence(self._delegate.sub_list(start, stop))
