"""Shared YAML catalog loader for explicitly selected product resources."""
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from importlib import resources
from importlib.metadata import distribution, PackageNotFoundError
from pathlib import Path
import sys
import logging
from .aing_lifecycle_status_1 import AIngLifecycleStatus_1

_LOGGER = logging.getLogger(__name__)
import yaml
from .aic_diagnostic_catalog import AIcDiagnosticCatalog
from .aing_diagnostic_information_parameter_type_1 import AIngDiagnosticInformationParameterType_1
from .impl.aicgd_diagnostic_catalog_1 import AIcgdDiagnosticCatalog_1
from .impl.aicgd_diagnostic_information_definition_1 import AIcgdDiagnosticInformationDefinition_1
from .impl.aicgd_diagnostic_information_parameter_definition_1 import AIcgdDiagnosticInformationParameterDefinition_1


class _UniqueLoader(yaml.SafeLoader):
    def construct_mapping(self, aNode, deep=False):
        self.flatten_mapping(aNode)
        locResult = {}
        for locKey, locValue in aNode.value:
            locName = self.construct_object(locKey, deep=deep)
            if locName in locResult:
                raise ValueError(f'Duplicate YAML key: {locName}')
            locResult[locName] = self.construct_object(locValue, deep=deep)
        return locResult


def _fields(aNode, aAllowed):
    if not isinstance(aNode, dict) or not aNode.keys() <= set(aAllowed):
        raise ValueError(f'Invalid catalog mapping: {aNode!r}')


def _text(aNode, aName):
    locValue = aNode.get(aName)
    if type(locValue) is not str:
        raise ValueError(f'Expected string {aName}')
    return locValue


def _array(aNode, aName):
    locValue = aNode.get(aName, [])
    if not isinstance(locValue, list):
        raise ValueError(f'Expected array {aName}')
    return locValue


class AIsDiagnosticCatalogLoader:
    @staticmethod
    def _empty(aCategory):
        locCatalog = AIcgdDiagnosticCatalog_1()
        locCatalog.setId(aCategory)
        return AIcDiagnosticCatalog(locCatalog)

    @staticmethod
    def load(aResource, aCategory):
        """Read a Traversable resource (including wheel/zip resources)."""
        try:
            locRoot = yaml.load(aResource.read_text(encoding='utf-8'), Loader=_UniqueLoader)
            _fields(locRoot, ('Id', 'Definitions'))
            locCatalog = AIcgdDiagnosticCatalog_1()
            locCatalog.setId(_text(locRoot, 'Id'))
            if locCatalog.getId() != aCategory:
                raise ValueError(f'Catalog ID does not match category {aCategory}')
            for locNode in _array(locRoot, 'Definitions'):
                _fields(locNode, ('Id', 'Message', 'Hint', 'DocumentationUrl', 'Parameters', 'LifecycleStatus', 'IntroducedInVersion', 'DeprecatedInVersion', 'RetiredInVersion', 'Notice', 'ReplacedByDefinitionIds', 'SymbolicName'))
                locDefinition = AIcgdDiagnosticInformationDefinition_1()
                locDefinition.setId(_text(locNode, 'Id'))
                locDefinition.setMessage(_text(locNode, 'Message'))
                locDefinition.setLifecycleStatus(AIngLifecycleStatus_1(_text(locNode, 'LifecycleStatus')))
                if not locDefinition.getId().startswith(aCategory + '-'):
                    _LOGGER.warning('Diagnostic definition ID %s does not match catalog prefix %s-', locDefinition.getId(), aCategory)
                for locReplacement in _array(locNode, 'ReplacedByDefinitionIds'):
                    if type(locReplacement) is not str or not locReplacement:
                        raise ValueError('Expected non-empty replacement definition ID')
                    locDefinition.getReplacedByDefinitionIdsList().append(locReplacement)
                if 'IntroducedInVersion' in locNode:
                    locDefinition.setIntroducedInVersion(_text(locNode, 'IntroducedInVersion'))
                if 'DeprecatedInVersion' in locNode:
                    locDefinition.setDeprecatedInVersion(_text(locNode, 'DeprecatedInVersion'))
                if 'RetiredInVersion' in locNode:
                    locDefinition.setRetiredInVersion(_text(locNode, 'RetiredInVersion'))
                if 'SymbolicName' in locNode:
                    locDefinition.setSymbolicName(_text(locNode, 'SymbolicName'))
                if 'Notice' in locNode:
                    locDefinition.setNotice(_text(locNode, 'Notice'))
                if 'Hint' in locNode:
                    locDefinition.setHint(_text(locNode, 'Hint'))
                if 'DocumentationUrl' in locNode:
                    locDefinition.setDocumentationUrl(AIcUri(_text(locNode, 'DocumentationUrl')))
                for locParam in _array(locNode, 'Parameters'):
                    _fields(locParam, ('Id', 'Type', 'Description'))
                    locParameter = AIcgdDiagnosticInformationParameterDefinition_1()
                    locParameter.setId(_text(locParam, 'Id'))
                    locParameter.setType(AIngDiagnosticInformationParameterType_1(_text(locParam, 'Type')))
                    if 'Description' in locParam:
                        locParameter.setDescription(_text(locParam, 'Description'))
                    locDefinition.getParametersList().append(locParameter)
                locCatalog.getDefinitionsList().append(locDefinition)
            return AIcDiagnosticCatalog(locCatalog.getReadOnlyProxy())
        except Exception:
            _LOGGER.warning('Cannot load diagnostic catalog %s from %s', aCategory, aResource, exc_info=True)
            return AIsDiagnosticCatalogLoader._empty(aCategory)

    @staticmethod
    def load_resource(aDistribution, aPackage, aFilename, aCategory):
        try:
            return AIsDiagnosticCatalogLoader._load_resource(aDistribution, aPackage, aFilename, aCategory)
        except Exception:
            _LOGGER.warning('Cannot resolve diagnostic catalog %s from %s/%s', aCategory, aPackage, aFilename, exc_info=True)
            return AIsDiagnosticCatalogLoader._empty(aCategory)

    @staticmethod
    def _load_resource(aDistribution, aPackage, aFilename, aCategory):
        locPath = aPackage.replace('.', '/') + '/' + aFilename
        # Source-mode bootstrap explicitly registers config roots on sys.path.
        for locRoot in sys.path:
            locRoot = Path(locRoot)
            if locRoot.name == 'config' and locRoot.joinpath(locPath).is_file():
                return AIsDiagnosticCatalogLoader.load(locRoot.joinpath(locPath), aCategory)
        # Installed artifacts: resolve only the owning distribution's files.
        try:
            locDist = distribution(aDistribution)
        except PackageNotFoundError:
            # Also supports explicitly staged package resources without metadata.
            return AIsDiagnosticCatalogLoader.load(resources.files(aPackage).joinpath(aFilename), aCategory)
        locMatches = [locFile for locFile in (locDist.files or ())
                      if str(locFile) == locPath or str(locFile).endswith('/' + locPath)]
        if len(locMatches) != 1:
            raise ValueError(f'Expected one catalog resource {locPath} in {aDistribution}')
        return AIsDiagnosticCatalogLoader.load(locDist.locate_file(locMatches[0]), aCategory)
