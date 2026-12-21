"""Common format-independent metadata contract for one effective SDO field."""
from __future__ import annotations
from typing import Any
from .aii_smart_data_object_field_default_metadata import AIiSmartDataObjectFieldDefaultMetadata

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectFieldMetadata(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """A field's semantic identity, canonical data name, type and annotation."""
    @abstractmethod
    def getSemanticFieldName(self) -> str: ...
    @abstractmethod
    def getDataFieldName(self) -> str: ...
    @abstractmethod
    def getEffectiveGetter(self) -> Any: ...
    @abstractmethod
    def getEffectiveReturnType(self) -> Any: ...
    @abstractmethod
    def getDefinition(self) -> Any: ...
    @abstractmethod
    def getDefault(self) -> AIiSmartDataObjectFieldDefaultMetadata | None: ...
    @abstractmethod
    def getSpecificValueMetadata(self, aValue: object) -> object: ...
