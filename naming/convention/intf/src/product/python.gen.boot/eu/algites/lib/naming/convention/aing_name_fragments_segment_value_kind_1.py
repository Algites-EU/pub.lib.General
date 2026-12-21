from __future__ import annotations
from typing import Any

from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem


class CONST:
    """Exact schema wire codes."""
    ENUM_ITEM_CODE___CONSTANT_STRING = 'constant_string'
    ENUM_ITEM_CODE___IDENTIFIER = 'identifier'
    ENUM_ITEM_CODE___VERSION = 'version'
    ENUM_ITEM_CODE___VARIABLE = 'variable'


class AIngNameFragmentsSegmentValueKind_1(AIiEnumItem, str, Enum, metaclass=AIcAbstractEnumMeta):
    """Determines how the segment value is interpreted during name construction.

    Canonical identity: eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValueKind; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/naming/convention/common-naming-conventions_1.jsondef.schema.json#/$defs/NameFragmentsSegmentValueKind; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.yamldef.schema.json#/$defs/NameFragmentsSegmentValueKind; version: 1.
    Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd}NameFragmentsSegmentValueKind; version: 1."""

    CONSTANT_STRING = CONST.ENUM_ITEM_CODE___CONSTANT_STRING
    IDENTIFIER = CONST.ENUM_ITEM_CODE___IDENTIFIER
    VERSION = CONST.ENUM_ITEM_CODE___VERSION
    VARIABLE = CONST.ENUM_ITEM_CODE___VARIABLE

    def code(self) -> str:
        """Return the exact typed wire code."""
        return self.value


AIngNameFragmentsSegmentValueKind_1.CONST = CONST
