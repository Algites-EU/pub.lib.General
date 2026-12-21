import pytest
from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import AIiSdoMergePolicy
from eu.algites.lib.data.smartdataobject.aic_standard_sdo_merge_policy import AIcStandardSdoMergePolicy
from eu.algites.lib.common.object.merging.aing_value_merge_strategy_1 import AIngValueMergeStrategy_1


def test_standard_policy_is_concrete_and_shared():
    with pytest.raises(TypeError):
        AIiSdoMergePolicy()
    policy = AIiSdoMergePolicy.standard()
    assert isinstance(policy, AIcStandardSdoMergePolicy)
    assert policy is AIiSdoMergePolicy.standard()
    assert policy.valueStrategy("field") == AIngValueMergeStrategy_1.MERGE_VALUE
