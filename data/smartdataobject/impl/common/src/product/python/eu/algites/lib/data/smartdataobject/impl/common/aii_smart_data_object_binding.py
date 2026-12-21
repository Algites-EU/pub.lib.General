"""A purpose-scoped binding for one concrete SDO implementation."""
from __future__ import annotations

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectFieldBinding(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """An optionally explicitly chosen nested SDO implementation."""
    @abstractmethod
    def getFieldMetadata(self) -> object: ...
    @abstractmethod
    def getImplementationClassOverride(self) -> type | None: ...

class AIiSmartDataObjectBinding(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Read-only contracts and SDO-valued field bindings for one class."""
    @abstractmethod
    def getImplementationClass(self) -> type: ...
    @abstractmethod
    def getMetadata(self) -> object: ...
    @abstractmethod
    def getDeclaredReadContracts(self) -> frozenset[type]: ...
    @abstractmethod
    def getEffectiveReadContracts(self) -> frozenset[type]: ...
    @abstractmethod
    def getFieldBindings(self) -> tuple[AIiSmartDataObjectFieldBinding, ...]: ...
    @abstractmethod
    def getFieldBinding(self, aSemanticFieldName: str) -> AIiSmartDataObjectFieldBinding | None: ...
