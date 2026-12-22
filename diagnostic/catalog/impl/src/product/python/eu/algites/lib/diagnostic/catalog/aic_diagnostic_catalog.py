"""Validated immutable catalog snapshot; no logging or severity policy."""
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_definition_1 import AIigDiagnosticInformationDefinition_1
from typing import Mapping
from typing import Optional
from typing import Tuple
import re
import math
from types import MappingProxyType
from .impl.aicgd_diagnostic_information_definition_1 import AIcgdDiagnosticInformationDefinition_1
from .impl.aicgd_diagnostic_information_parameter_definition_1 import AIcgdDiagnosticInformationParameterDefinition_1
from .aing_lifecycle_status_1 import AIngLifecycleStatus_1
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
        locDefinitions = {}
        for locItem in aCatalog.getDefinitionsList():
            locId = locItem.getId()
            locMessage = locItem.getMessage()
            locHint = locItem.getHint()
            if not isinstance(locItem.getLifecycleStatus(), AIngLifecycleStatus_1) or not locId or locId in self._items or not locMessage or locHint == '':
                _fail('Invalid or duplicate diagnostic information definition ' + str(locId))
            locCopy = AIcgdDiagnosticInformationDefinition_1()
            locCopy.setId(locId)
            locCopy.setMessage(locMessage)
            locCopy.setLifecycleStatus(locItem.getLifecycleStatus())
            if locItem.getHint() is not None:
                locCopy.setHint(locItem.getHint())
            if locItem.getDocumentationUrl() is not None:
                locCopy.setDocumentationUrl(locItem.getDocumentationUrl())
            if locItem.getIntroducedInVersion() is not None:
                locCopy.setIntroducedInVersion(locItem.getIntroducedInVersion())
            if locItem.getDeprecatedInVersion() is not None:
                locCopy.setDeprecatedInVersion(locItem.getDeprecatedInVersion())
            if locItem.getRetiredInVersion() is not None:
                locCopy.setRetiredInVersion(locItem.getRetiredInVersion())
            if locItem.getSymbolicName() is not None:
                if not re.fullmatch(r'[A-Z][A-Z0-9_]*', locItem.getSymbolicName()):
                    _fail('Invalid symbolic name')
                locCopy.setSymbolicName(locItem.getSymbolicName())
            if locItem.getNotice() is not None:
                locCopy.setNotice(locItem.getNotice())
            locCopy.getReplacedByDefinitionIdsList().extend(locItem.getReplacedByDefinitionIdsList() or ())
            locTypes = {}
            for locParam in locItem.getParametersList():
                locName = locParam.getId()
                locKind = locParam.getType()
                if not locName or not _ID.fullmatch(locName) or locName in locTypes or not isinstance(locKind, Kind):
                    _fail('Invalid or duplicate parameter ' + str(locName))
                locParamCopy = AIcgdDiagnosticInformationParameterDefinition_1()
                locParamCopy.setId(locName)
                locParamCopy.setType(locKind)
                if locParam.getDescription() is not None:
                    locParamCopy.setDescription(locParam.getDescription())
                locCopy.getParametersList().append(locParamCopy)
                locTypes[locName] = locKind
            locDummy = dict.fromkeys(locTypes, '')
            _render(locMessage, locDummy)
            _render(locHint, locDummy)
            locDefinitions[locId] = locCopy.getReadOnlyProxy()
            self._items[locId] = (locMessage, locHint, str(locItem.getDocumentationUrl()) if locItem.getDocumentationUrl() is not None else None, locTypes)

        self._definitions_by_id = MappingProxyType(locDefinitions)
        self._definitions = tuple(locDefinitions.values())

    def getDefinition(self, aDefinitionId: str) -> Optional[AIigDiagnosticInformationDefinition_1]:
        return self._definitions_by_id.get(aDefinitionId)

    def getDefinitions(self) -> Tuple[AIigDiagnosticInformationDefinition_1, ...]:
        return self._definitions

    def create(self, aDefinitionId: str, aParameters: Mapping[str, object]) -> AIcdDiagnosticInformation:
        if aDefinitionId not in self._items:
            return AIcdDiagnosticInformation(self._id, aDefinitionId, dict(aParameters),
                f'*** catalog {self._id} does not contain the diagnostic item definition for code {aDefinitionId} ***', None, None)
        locMessage, locHint, locUrl, locTypes = self._items[aDefinitionId]
        locValues = dict(aParameters)
        if locValues.keys() != locTypes.keys():
            _fail('Parameter names do not match declaration')
        locRendered = {locName: _value(locTypes[locName], locValue) for locName, locValue in locValues.items()}
        return AIcdDiagnosticInformation(self._id, aDefinitionId, locValues, _render(locMessage, locRendered), _render(locHint, locRendered), locUrl)
