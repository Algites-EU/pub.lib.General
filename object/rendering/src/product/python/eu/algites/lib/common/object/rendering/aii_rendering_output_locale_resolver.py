from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
class AIiRenderingOutputLocaleResolver(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def resolveLocale(self) -> str: ...
