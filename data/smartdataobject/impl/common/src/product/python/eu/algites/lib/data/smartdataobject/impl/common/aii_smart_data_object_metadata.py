"""Format-neutral metadata contract for a concrete SDO implementation."""
from __future__ import annotations
from .aii_smart_data_object_field_metadata import AIiSmartDataObjectFieldMetadata

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectMetadata(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Class metadata with optional format-provider contributions."""
    @abstractmethod
    def getImplementationClass(self) -> type: ...
    @abstractmethod
    def getFields(self) -> tuple[AIiSmartDataObjectFieldMetadata, ...]: ...
    @abstractmethod
    def getField(self, aSemanticFieldName: str) -> AIiSmartDataObjectFieldMetadata | None: ...
    @abstractmethod
    def getFormatBindings(self) -> tuple[object, ...]: ...
    @abstractmethod
    def getFormatBinding(self, aFormatId: str, aProviderId: str) -> object | None: ...
