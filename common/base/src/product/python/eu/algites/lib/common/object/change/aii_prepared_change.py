"""Nominal contract for a prepared change with a preflight and nonvalidating commit."""
from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta


class AIiPreparedChange(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def beforeChange(self) -> None: ...

    @abstractmethod
    def commitWithoutValidation(self) -> None: ...

    @abstractmethod
    def afterChange(self) -> None: ...
