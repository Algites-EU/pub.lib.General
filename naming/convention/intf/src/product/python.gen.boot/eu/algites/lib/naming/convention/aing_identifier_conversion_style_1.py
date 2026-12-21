from __future__ import annotations
from typing import Any

from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem


class CONST:
    """Exact schema wire codes."""
    ENUM_ITEM_CODE___LOWER_FLAT = 'lower_flat'
    ENUM_ITEM_CODE___UPPER_FLAT = 'upper_flat'
    ENUM_ITEM_CODE___LOWER_SNAKE = 'lower_snake'
    ENUM_ITEM_CODE___OPTIONALLY_QUALIFIED_LOWER_SNAKE = 'optionally_qualified_lower_snake'
    ENUM_ITEM_CODE___UPPER_SNAKE = 'upper_snake'
    ENUM_ITEM_CODE___LOWER_CAMEL = 'lower_camel'
    ENUM_ITEM_CODE___UPPER_CAMEL = 'upper_camel'
    ENUM_ITEM_CODE___LOWER_KEBAB = 'lower_kebab'
    ENUM_ITEM_CODE___UPPER_KEBAB = 'upper_kebab'


class AIngIdentifierConversionStyle_1(AIiEnumItem, str, Enum, metaclass=AIcAbstractEnumMeta):
    """Optional lexical splitting and formatting policy. Custom regex conventions without a conversion style are validation-only. The style, not the naming convention ID, controls conversion.

    Canonical identity: eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConversionStyle; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/naming/convention/common-naming-conventions_1.jsondef.schema.json#/$defs/IdentifierConversionStyle; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.yamldef.schema.json#/$defs/IdentifierConversionStyle; version: 1.
    Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd}IdentifierConversionStyle; version: 1."""

    LOWER_FLAT = CONST.ENUM_ITEM_CODE___LOWER_FLAT
    UPPER_FLAT = CONST.ENUM_ITEM_CODE___UPPER_FLAT
    LOWER_SNAKE = CONST.ENUM_ITEM_CODE___LOWER_SNAKE
    OPTIONALLY_QUALIFIED_LOWER_SNAKE = CONST.ENUM_ITEM_CODE___OPTIONALLY_QUALIFIED_LOWER_SNAKE
    UPPER_SNAKE = CONST.ENUM_ITEM_CODE___UPPER_SNAKE
    LOWER_CAMEL = CONST.ENUM_ITEM_CODE___LOWER_CAMEL
    UPPER_CAMEL = CONST.ENUM_ITEM_CODE___UPPER_CAMEL
    LOWER_KEBAB = CONST.ENUM_ITEM_CODE___LOWER_KEBAB
    UPPER_KEBAB = CONST.ENUM_ITEM_CODE___UPPER_KEBAB

    def code(self) -> str:
        """Return the exact typed wire code."""
        return self.value


AIngIdentifierConversionStyle_1.CONST = CONST
