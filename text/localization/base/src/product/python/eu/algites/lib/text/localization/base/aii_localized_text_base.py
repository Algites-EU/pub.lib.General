from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from abc import abstractmethod
from collections.abc import Iterable
from .aii_localized_text_variant_base import AIiLocalizedTextVariantBase


class AIiLocalizedTextBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """SDO-independent read contract."""
    def getResourceKey(self) -> str | None:
        return None

    @abstractmethod
    def getVariantsList(self) -> Iterable[AIiLocalizedTextVariantBase]:
        raise NotImplementedError
