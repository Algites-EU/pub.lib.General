from __future__ import annotations
from typing import Any

from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem


class CONST:
    """Exact schema wire codes."""
    ENUM_ITEM_CODE___ACTIVE = 'ACTIVE'
    ENUM_ITEM_CODE___DEPRECATED = 'DEPRECATED'
    ENUM_ITEM_CODE___RETIRED = 'RETIRED'


class AIngLifecycleStatus_1(AIiEnumItem, str, Enum, metaclass=AIcAbstractEnumMeta):
    """Schema enum

    Canonical identity: eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/LifecycleStatus; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json#/$defs/LifecycleStatus; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json#/$defs/LifecycleStatus; version: 1.
    Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd}LifecycleStatus; version: 1."""

    ACTIVE = CONST.ENUM_ITEM_CODE___ACTIVE
    DEPRECATED = CONST.ENUM_ITEM_CODE___DEPRECATED
    RETIRED = CONST.ENUM_ITEM_CODE___RETIRED

    def code(self) -> str:
        """Return the exact typed wire code."""
        return self.value


AIngLifecycleStatus_1.CONST = CONST
