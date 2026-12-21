from abc import abstractmethod
from typing import Callable, Mapping, Any
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta


class AIiUidPartMetadata(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def displayLabelSupplier(self) -> Callable[[], str]: ...

    @abstractmethod
    def requiredForOrigin(self) -> Mapping[Any, bool]: ...
