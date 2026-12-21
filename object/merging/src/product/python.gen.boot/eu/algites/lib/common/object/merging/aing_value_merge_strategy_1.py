from __future__ import annotations
from typing import Any

from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem


class CONST:
    """Exact schema wire codes."""
    # Replace the value in its owning slot with the incoming value. For reference types, assign the incoming reference without modifying either referenced object.
    ENUM_ITEM_CODE___REPLACE_VALUE = 'replace_value'
    # Preserve the existing object and merge incoming content according to the applicable type-specific policy.
    ENUM_ITEM_CODE___MERGE_VALUE = 'merge_value'


class AIngValueMergeStrategy_1(AIiEnumItem, str, Enum, metaclass=AIcAbstractEnumMeta):
    """Controls how an existing object and an incoming object are combined.

    Canonical identity: eu.algites.lib.common.object.merging.value-merge-strategy; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/common/object/merging/value-merge-strategy_1.jsondef.schema.json; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/common/object/merging/value-merge-strategy_1.yamldef.schema.json; version: 1.
    Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/common/object/merging/value-merge-strategy_1.xsd}ValueMergeStrategy; version: 1."""

    # Replace the value in its owning slot with the incoming value. For reference types, assign the incoming reference without modifying either referenced object.
    REPLACE_VALUE = CONST.ENUM_ITEM_CODE___REPLACE_VALUE
    # Preserve the existing object and merge incoming content according to the applicable type-specific policy.
    MERGE_VALUE = CONST.ENUM_ITEM_CODE___MERGE_VALUE

    def code(self) -> str:
        """Return the exact typed wire code."""
        return self.value


AIngValueMergeStrategy_1.CONST = CONST
