"""Shared base for nested generated read-only SmartDataObject proxies."""
from __future__ import annotations
from typing import Generic, TypeVar
from eu.algites.lib.data.smartdataobject.aii_sdo_value_source import AIiSdoValueSource

P = TypeVar('P')


class AIcSmartDataObjectProxy(AIiSdoValueSource, Generic[P]):
    """Live non-writable view of a specific SDO, holding only one source reference."""

    def __init__(self, aObject: P) -> None:
        """Retain a non-null source without reading partially initialized fields."""
        if aObject is None:
            raise TypeError('aObject must not be None')
        self._proxied_object = aObject

    def __eq__(self, aOther: object) -> bool:
        """Compare this view as its underlying writable SDO, symmetrically."""
        from .ais_smart_data_object_graph_values import equivalent
        return equivalent(self._proxied_object, aOther)

    def __hash__(self) -> int:
        """Use the same cycle-safe content hash as the writable delegate."""
        return hash(self._proxied_object)

    def _getProxiedObject(self) -> P:
        """Access the mutable underlying object from generated proxy code only."""
        return self._proxied_object

    def _getReadOnlyEffectiveField(self, field: str):
        """Read and safely project an effective field without writing it."""
        return self._proxied_object._read_only_value(self._proxied_object.get_EffectiveField(field))

    def _getReadOnlyRawField(self, field: str):
        """Read and safely project a raw field without applying defaults."""
        return self._proxied_object._read_only_value(self._proxied_object.get_RawField(field))

    def _getReadOnlyCollectionField(self, field: str, mapped: bool):
        """Read a list as a protected virtual view, leaving unset fields absent."""
        return self._proxied_object.get_ReadOnlyCollectionField(field, mapped)

    def _isReadOnlyFieldPresent(self, field: str) -> bool:
        """Query raw presence without materializing the field."""
        return self._proxied_object.isPresent_Field(field)

    def _isReadOnlyFieldEmpty(self, field: str) -> bool:
        """Query explicit EMPTY state without materializing the field."""
        return self._proxied_object.isEmpty_Field(field)
