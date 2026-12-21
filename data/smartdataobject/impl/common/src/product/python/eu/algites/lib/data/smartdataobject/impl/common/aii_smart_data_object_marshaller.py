"""Marshal a concrete SDO graph using a purpose-scoped binding registry."""
from __future__ import annotations

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectMarshaller(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Transform a typed SDO instance into one supported external representation."""
    @abstractmethod
    def marshal(self, aObject: object, aRegistry: object) -> str: ...
