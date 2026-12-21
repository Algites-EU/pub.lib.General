from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
class AIiFieldLabelResolver(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    @abstractmethod
    def resolveLabel(self, aOwnerClass: type, aFieldName: str, aOutputPurpose, aOutputFormat, aOutputLocale) -> str | None: ...
