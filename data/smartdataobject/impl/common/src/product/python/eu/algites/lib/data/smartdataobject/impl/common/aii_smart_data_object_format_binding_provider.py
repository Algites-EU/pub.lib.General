"""Extensible metadata and codec service-provider contract."""
from __future__ import annotations

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectFormatBindingProvider(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Discoverable service providing one binding interpretation of a format."""
    @abstractmethod
    def getFormatId(self) -> str: ...
    @abstractmethod
    def getProviderId(self) -> str: ...
    @abstractmethod
    def resolveMetadata(self, aMetadata: object) -> object | None: ...
    @abstractmethod
    def createMarshaller(self) -> object: ...
    @abstractmethod
    def createUnmarshaller(self) -> object: ...
