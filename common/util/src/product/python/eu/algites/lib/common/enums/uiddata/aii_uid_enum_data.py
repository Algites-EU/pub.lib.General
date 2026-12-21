from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Any
class AIiUidEnumData(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def getDataType(self) -> Any: ...
    def uid(self) -> str: ...
    def getDataRecord(self):
        from eu.algites.lib.common.enums.uiddata.ais_uid_enum_data_utils import AIsUidEnumDataUtils
        return AIsUidEnumDataUtils.parseUid(self.getDataType(), self.uid())
