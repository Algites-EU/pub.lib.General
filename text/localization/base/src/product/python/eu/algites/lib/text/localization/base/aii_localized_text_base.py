from abc import ABCMeta, abstractmethod
from collections.abc import Iterable
from .aii_localized_text_variant_base import AIiLocalizedTextVariantBase


class AIiLocalizedTextBase(metaclass=ABCMeta):
    """SDO-independent read contract."""
    def getResourceKey(self) -> str | None:
        return None

    @abstractmethod
    def getVariantsList(self) -> Iterable[AIiLocalizedTextVariantBase]:
        raise NotImplementedError
