"""Default field value interface."""
from typing import Any

from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiFieldDefaultValueResolver(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Resolves a default without modifying field raw presence."""
    @abstractmethod
    def resolve_default(self, owner_class: type, getter_name: str) -> Any: ...
