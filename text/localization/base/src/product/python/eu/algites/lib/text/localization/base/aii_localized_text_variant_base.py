from abc import ABCMeta, abstractmethod


class AIiLocalizedTextVariantBase(metaclass=ABCMeta):
    """SDO-independent read contract."""
    @abstractmethod
    def getLanguage(self) -> str | None:
        raise NotImplementedError

    @abstractmethod
    def getText(self) -> str:
        raise NotImplementedError
