"""Bounded-list wrapper that presents embedded SDOs via their read-only proxies."""
from __future__ import annotations
from eu.algites.lib.common.list.aic_read_only_bounded_list import AIcReadOnlyBoundedList


class AIcSdoReadOnlyBoundedList(AIcReadOnlyBoundedList):
    """Live SDO-aware list exposing read-only proxies for all nested SDOs."""

    def __getitem__(self, index):
        """Read and adapt a member or slice without modifying the source."""
        from .aic_smart_data_object import AIcSmartDataObject
        result = self._delegate[index]
        if isinstance(index, slice):
            return tuple(AIcSmartDataObject._read_only_value(v) for v in result)
        return AIcSmartDataObject._read_only_value(result)

    def __iter__(self):
        """Yield protected members without ever exposing the source iterator."""
        for index in range(len(self)):
            yield self[index]
