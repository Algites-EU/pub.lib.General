"""Typed metadata contributions provided by one independent format plugin."""
from __future__ import annotations

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectFormatBindingMetadata(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """One immutable format/provider contribution for an implementation class."""
    @abstractmethod
    def getFormatId(self) -> str: ...
    @abstractmethod
    def getProviderId(self) -> str: ...
