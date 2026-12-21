"""Resolved field default metadata; a descriptor may contain an explicit None."""
from typing import Any
from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiSmartDataObjectFieldDefaultMetadata(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def getKind(self) -> AInDataObjectFieldDefaultKind: ...
    @abstractmethod
    def getValue(self) -> Any: ...
