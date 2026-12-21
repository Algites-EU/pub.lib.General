"""Format-independent text profile identifier and syntax code."""
from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiTextFormatProfile(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """A profile's ID is the category of its CPDiscovery string renderer."""
    @abstractmethod
    def getId(self) -> str: ...
    @abstractmethod
    def getFormatTypeCode(self) -> str: ...
