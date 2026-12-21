from __future__ import annotations
from typing import Any

from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem


class CONST:
    """Exact schema wire codes."""
    ENUM_ITEM_CODE___STRING = 'STRING'
    ENUM_ITEM_CODE___INTEGER = 'INTEGER'
    ENUM_ITEM_CODE___NUMBER = 'NUMBER'
    ENUM_ITEM_CODE___BOOLEAN = 'BOOLEAN'


class AIngDiagnosticInformationParameterType_1(AIiEnumItem, str, Enum, metaclass=AIcAbstractEnumMeta):
    """Schema enum

    Canonical identity: eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterType; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json#/$defs/DiagnosticInformationParameterType; version: 1.
    Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json#/$defs/DiagnosticInformationParameterType; version: 1.
    Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd}DiagnosticInformationParameterType; version: 1."""

    STRING = CONST.ENUM_ITEM_CODE___STRING
    INTEGER = CONST.ENUM_ITEM_CODE___INTEGER
    NUMBER = CONST.ENUM_ITEM_CODE___NUMBER
    BOOLEAN = CONST.ENUM_ITEM_CODE___BOOLEAN

    def code(self) -> str:
        """Return the exact typed wire code."""
        return self.value


AIngDiagnosticInformationParameterType_1.CONST = CONST
