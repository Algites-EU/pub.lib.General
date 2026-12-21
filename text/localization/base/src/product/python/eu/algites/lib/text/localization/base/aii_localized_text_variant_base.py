from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from abc import abstractmethod


class AIiLocalizedTextVariantBase(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """SDO-independent read contract."""
    @abstractmethod
    def getLanguage(self) -> str | None:
        raise NotImplementedError

    @abstractmethod
    def getText(self) -> str:
        raise NotImplementedError
