"""Nominal contract for values with stable external text."""
from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta


class AIiTextuallySerializable(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def to_serialized_text(self) -> str:
        ...
