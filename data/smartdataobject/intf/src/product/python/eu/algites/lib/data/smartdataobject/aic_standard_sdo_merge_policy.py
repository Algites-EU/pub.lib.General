"""Standard SDO merge policy implementation."""
from typing import Final
from .aii_sdo_merge_policy import AIiSdoMergePolicy


class AIcStandardSdoMergePolicy(AIiSdoMergePolicy):
    """Default merge policy."""


STANDARD_SDO_MERGE_POLICY: Final[AIiSdoMergePolicy] = AIcStandardSdoMergePolicy()
