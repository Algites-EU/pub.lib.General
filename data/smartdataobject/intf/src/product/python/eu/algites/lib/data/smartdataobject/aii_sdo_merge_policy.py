"""SDO list / object merge strategies; decisions use semantic target paths."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from eu.algites.lib.common.object.merging.aing_value_merge_strategy_1 import AIngValueMergeStrategy_1
from eu.algites.lib.common.object.merging.aing_list_merge_strategy_1 import AIngListMergeStrategy_1

class AIiSdoMergePolicy(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def valueStrategy(self, aPath: str) -> AIngValueMergeStrategy_1:
        return AIngValueMergeStrategy_1.MERGE_VALUE
    def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1:
        return AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING if aMapped else AIngListMergeStrategy_1.APPEND_DISTINCT_ITEMS
    def mergeKeyId(self, aPath: str) -> str | None:
        return None
    def matchedItemValueStrategy(self, aPath: str) -> AIngValueMergeStrategy_1:
        return AIngValueMergeStrategy_1.MERGE_VALUE
    @staticmethod
    def standard() -> 'AIiSdoMergePolicy':
        from .aic_standard_sdo_merge_policy import STANDARD_SDO_MERGE_POLICY
        return STANDARD_SDO_MERGE_POLICY

