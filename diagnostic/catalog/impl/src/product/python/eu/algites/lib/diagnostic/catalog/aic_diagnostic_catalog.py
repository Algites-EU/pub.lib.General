"""Validated immutable catalog snapshot; no logging or severity policy."""
import re
import math
from .aii_diagnostic_catalog import AIiDiagnosticCatalog
from .aicd_diagnostic_information import AIcdDiagnosticInformation
from .aing_diagnostic_information_parameter_type_1 import AIngDiagnosticInformationParameterType_1 as Kind

_TOKEN = re.compile(r'\{\{|\}\}|\{([A-Za-z_][A-Za-z0-9_]*)\}|[{}]')
_ID = re.compile(r'[A-Za-z_][A-Za-z0-9_]*')

def _fail(aMessage):
    raise ValueError(aMessage + '. Hint: check the catalog definition and supplied parameter names and types.')

def _render(aText, aValues):
    if aText is None:
        return None
    def replace(aMatch):
        locToken = aMatch.group()
        if locToken in ('{{', '}}'):
            return locToken[0]
        locName = aMatch.group(1)
        if locName is None or locName not in aValues:
            _fail('Invalid or undeclared placeholder ' + locToken)
        return aValues[locName]
    return _TOKEN.sub(replace, aText)

def _value(aKind, aValue):
    if aKind == Kind.STRING and type(aValue) is str:
        return aValue
    if aKind == Kind.BOOLEAN and type(aValue) is bool:
        return 'true' if aValue else 'false'
    if aKind in (Kind.INTEGER, Kind.NUMBER) and type(aValue) is int:
        return str(aValue)
    if aKind == Kind.NUMBER and type(aValue) is float and math.isfinite(aValue):
        from decimal import Decimal
        return format(Decimal(str(aValue)), 'f')
    _fail('Invalid parameter value for ' + str(aKind))

class AIcDiagnosticCatalog(AIiDiagnosticCatalog):
    def __init__(self, aCatalog):
        self._id = aCatalog.getId()
        if not self._id:
            _fail('Missing catalog ID')
        self._items = {}
        for locItem in aCatalog.getDefinitionsList():
            locId = locItem.getId()
            locMessage = locItem.getMessage()
            locHint = locItem.getHint()
            if not locId or locId in self._items or not locMessage or locHint == '':
                _fail('Invalid or duplicate diagnostic information definition ' + str(locId))
            locTypes = {}
            for locParam in locItem.getParametersList():
                locName = locParam.getId()
                locKind = locParam.getType()
                if not locName or not _ID.fullmatch(locName) or locName in locTypes or not isinstance(locKind, Kind):
                    _fail('Invalid or duplicate parameter ' + str(locName))
                locTypes[locName] = locKind
            locDummy = dict.fromkeys(locTypes, '')
            _render(locMessage, locDummy)
            _render(locHint, locDummy)
            self._items[locId] = (locMessage, locHint, locItem.getDocumentationUrl(), locTypes)

    def create(self, aDefinitionId, aParameters):
        if aDefinitionId not in self._items:
            _fail('Unknown diagnostic information definition ' + str(aDefinitionId))
        locMessage, locHint, locUrl, locTypes = self._items[aDefinitionId]
        locValues = dict(aParameters)
        if locValues.keys() != locTypes.keys():
            _fail('Parameter names do not match declaration')
        locRendered = {locName: _value(locTypes[locName], locValue) for locName, locValue in locValues.items()}
        return AIcdDiagnosticInformation(self._id, aDefinitionId, locValues, _render(locMessage, locRendered), _render(locHint, locRendered), locUrl)
