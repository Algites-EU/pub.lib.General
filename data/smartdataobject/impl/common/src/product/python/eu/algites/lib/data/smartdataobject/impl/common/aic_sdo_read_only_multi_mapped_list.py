"""Indexed read-only SDO list, including protected index-map values."""
from __future__ import annotations
from collections.abc import Mapping, Sequence
from eu.algites.lib.common.list.aic_read_only_multi_mapped_list import AIcReadOnlyMultiMappedList


class _SdoReadOnlyMap(Mapping):
    """Read-only key map that adapts every indexed SDO value on read."""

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


class _SdoReadOnlySequence(Sequence):
    """Live indexed-member view that never exposes writable SDO members."""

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


class AIcSdoReadOnlyMultiMappedList(AIcReadOnlyMultiMappedList):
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

    def map_by_key_type(self, definition):
        """Return non-mutable indexed map with deeply projected SDO values."""
        return _SdoReadOnlyMap(self._delegate.map_by_key_type(definition))

    def get_one_key_map(self):
        """Return the only key map with protected values."""
        return _SdoReadOnlyMap(self._delegate.get_one_key_map())

    def copy_range(self, start: int, stop: int):
        """Return a read-only SDO-aware wrapper of a detached range copy."""
        return AIcSdoReadOnlyMultiMappedList(self._delegate.copy_range(start, stop))

    def sub_list(self, start: int, stop: int):
        """Return a live membership sublist with SDO elements proxy-projected."""
        return _SdoReadOnlySequence(self._delegate.sub_list(start, stop))
