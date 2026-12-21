"""Abstract base for schema-typed SmartDataObjects."""
from __future__ import annotations
from abc import abstractmethod
from functools import lru_cache
from typing import Self
from eu.algites.lib.common.object.cloning.ais_deep_clone_utils import AIsDeepCloneUtils
from eu.algites.lib.data.smartdataobject.aii_typed_smart_data_object import AIiTypedSmartDataObject
from .aic_smart_data_object import AIcSmartDataObject


class AIcTypedSmartDataObject(AIcSmartDataObject, AIiTypedSmartDataObject, abstract=True):
    """Resolve registry-owned metadata without retaining instance metadata references."""

    @abstractmethod
    def __init__(self, aMapping=None):
        """Initialize the common storage; concrete implementations own construction."""
        super().__init__(aMapping)

    def createEmptyClone(self) -> Self:
        """Allocate the same concrete type with new fields and read-only proxy."""
        try:
            clone = type(self)()
        except TypeError as exc:
            raise TypeError(f'Cannot construct SDO clone of {type(self).__module__}.{type(self).__qualname__}; a no-argument constructor is required') from exc
        return AIsDeepCloneUtils.checkedClone(self, clone)

    def _metadata(self):
        from .ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry
        return AIsSmartDataObjectMetadataRegistry.forType(type(self))

    def _indexDefinitions(self, aFieldName: str):
        return self._compiledKeyDefinitions(type(self), aFieldName)

    @staticmethod
    @lru_cache(maxsize=None)
    def _compiledKeyDefinitions(implementation_type: type, field_name: str):
        """Immutable schema-derived index definitions shared by SDO instances."""
        from .ais_smart_data_object_metadata_registry import AIsSmartDataObjectMetadataRegistry
        from .aic_sdo_resolved_key_definition import AIcSdoResolvedKeyDefinition
        field = AIsSmartDataObjectMetadataRegistry.forType(implementation_type).getField(field_name)
        return tuple(AIcSdoResolvedKeyDefinition(str(name), tuple(paths), bool(required))
                     for name, paths, required in field.getKeyDefinitions())
