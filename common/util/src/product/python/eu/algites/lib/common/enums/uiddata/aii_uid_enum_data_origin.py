from abc import abstractmethod
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem
class AIiUidEnumDataOrigin(AIiEnumItem, abstract=True):
    @abstractmethod
    def namespaceUsed(self) -> bool: ...
