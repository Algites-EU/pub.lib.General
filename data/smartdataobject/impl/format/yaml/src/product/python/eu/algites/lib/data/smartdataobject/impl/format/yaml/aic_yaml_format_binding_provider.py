"""YAML format provider with safe loading and no arbitrary object constructors."""
from __future__ import annotations
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_metadata import AIiSmartDataObjectFormatBindingMetadata
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider import AIiSmartDataObjectFormatBindingProvider
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_marshaller import AIiSmartDataObjectMarshaller
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_unmarshaller import AIiSmartDataObjectUnmarshaller
from eu.algites.lib.data.smartdataobject.impl.common.wire_format import wire_format
from eu.algites.lib.data.smartdataobject.impl.common.ain_unmarshalling_dynamic_schema_handling_kind import AInUnmarshallingDynamicSchemaHandlingKind as Handling
from dataclasses import dataclass
from typing import Any
import yaml
from eu.algites.lib.diagnostic.catalog.ais_sdo_diagnostics import diagnostic_text
from eu.algites.lib.data.smartdataobject.impl.diagnostic.ais_sdo_diagnostic_ids import AIsSdoDiagnosticIds
import re
from decimal import Decimal
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_data_tree import AIsSmartDataObjectDataTree
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_factory import AIsSmartDataObjectFactory

@dataclass(frozen=True)
class _YamlMetadata(AIiSmartDataObjectFormatBindingMetadata):
    """YAML binding metadata derived from JSON Schema metadata."""
    definition: Any
    def getFormatId(self) -> str: return 'YAML'
    def getProviderId(self) -> str: return 'algites-yaml'

class _NoDuplicateSafeLoader(yaml.SafeLoader):
    """Safe YAML loader that rejects ambiguous duplicate mapping keys."""

def _unique_map(loader, node):
    result = {}
    for key_node, value_node in node.value:
        key = loader.construct_object(key_node, deep=True)
        if not isinstance(key, (str, int, float, bool, type(None))):
            raise ValueError('Unsupported YAML key type')
        if key in result: raise ValueError('Duplicate YAML key: ' + str(key))
        result[key] = loader.construct_object(value_node, deep=True)
    return result
_NoDuplicateSafeLoader.add_constructor(yaml.resolver.BaseResolver.DEFAULT_MAPPING_TAG, _unique_map)

class _DecimalSafeDumper(yaml.SafeDumper):
    pass

def _decimal(loader, node):
    value = Decimal(loader.construct_scalar(node).replace('_', ''))
    if not value.is_finite():
        raise ValueError('Non-finite YAML decimal')
    return value

def _represent_decimal(dumper, value):
    text = str(value)
    if 'E' in text and '.' not in text:
        text = text.replace('E', '.0E', 1)
    elif not any(ch in text for ch in '.eE'):
        text += '.0'
    return dumper.represent_scalar('tag:yaml.org,2002:float', text)

_NoDuplicateSafeLoader.add_implicit_resolver('tag:yaml.org,2002:float',
    re.compile(r'^[-+]?[0-9]+(?:\.[0-9]+)?[eE][-+]?[0-9]+$'), list('-+0123456789'))
_NoDuplicateSafeLoader.add_constructor('tag:yaml.org,2002:float', _decimal)
_DecimalSafeDumper.add_representer(Decimal, _represent_decimal)


class _Marshaller(AIiSmartDataObjectMarshaller):
    def marshal(self, aObject: object, aRegistry: object) -> str:
        with wire_format("yaml"):
            return yaml.dump(AIsSmartDataObjectDataTree.toVariantData(aObject, aRegistry), Dumper=_DecimalSafeDumper,
                                  allow_unicode=True, sort_keys=False)

class _Unmarshaller(AIiSmartDataObjectUnmarshaller):
    def unmarshal(self, aText: str, aReadContract: type, aRegistry: object, aDynamicSchemaHandlingKind: Handling=Handling.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> object:
        aRegistry = aDynamicSchemaHandlingKind.selectRegistry(aRegistry)
        with wire_format("yaml"):
            return AIsSmartDataObjectFactory.fromData(aReadContract, self._parse(aText), aRegistry)

    def unmarshalVariant(self, aText: str, aIdentity: object, aRegistry: object, aDynamicSchemaHandlingKind: Handling=Handling.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> object:
        from eu.algites.lib.data.smartdataobject.impl.common.ais_variant_smart_data_objects import AIsVariantSmartDataObjects
        aRegistry = aDynamicSchemaHandlingKind.selectRegistry(aRegistry)
        with wire_format("yaml"):
            return AIsVariantSmartDataObjects.fromData(aIdentity, self._parse(aText), aRegistry)

    @staticmethod
    def _parse(aText):
        if len(aText) > 8_000_000: raise ValueError('YAML input size limit exceeded')
        try:
            return yaml.load(aText, Loader=_NoDuplicateSafeLoader)
        except yaml.MarkedYAMLError as locError:
            locMark = locError.problem_mark
            locMessage = diagnostic_text(AIsSdoDiagnosticIds.Error.E00002__INVALID_DOCUMENT_SYNTAX,
                'YAML', locMark.line + 1 if locMark else 0, locMark.column + 1 if locMark else 0,
                locError.problem or str(locError))
            raise yaml.YAMLError(locMessage) from locError

class AIcYamlFormatBindingProvider(AIiSmartDataObjectFormatBindingProvider):
    """Service-discoverable YAML provider without legacy SDO type markers."""
    def getFormatId(self) -> str: return 'YAML'
    def getProviderId(self) -> str: return 'algites-yaml'
    def resolveMetadata(self, aMetadata: object) -> object | None:
        for owner in aMetadata.getImplementationClass().__mro__:
            schema = AIsAnnotationRegistry.getDeclaredAnnotation(owner, AIaDataObjectYamlSchema) or AIsAnnotationRegistry.getDeclaredAnnotation(owner, AIaDataObjectJsonSchema)
            if schema is not None: return _YamlMetadata(schema)
        return None
    def createMarshaller(self) -> object: return _Marshaller()
    def createUnmarshaller(self) -> object: return _Unmarshaller()
