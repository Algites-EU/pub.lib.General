"""JSON format provider for the independent common SDO implementation."""
from __future__ import annotations
from eu.algites.lib.data.smartdataobject.impl.common.wire_format import wire_format
from eu.algites.lib.data.smartdataobject.impl.common.ain_unmarshalling_dynamic_schema_handling_kind import AInUnmarshallingDynamicSchemaHandlingKind as Handling
from dataclasses import dataclass
from typing import Any
import json
from decimal import Decimal
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_data_tree import AIsSmartDataObjectDataTree
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_factory import AIsSmartDataObjectFactory

@dataclass(frozen=True)
class _JsonMetadata:
    """Format-specific JSON Schema contribution for one SDO implementation."""
    definition: Any
    def getFormatId(self) -> str: return 'JSON'
    def getProviderId(self) -> str: return 'algites-json'

def _write(value):
    if isinstance(value, Decimal):
        if not value.is_finite():
            raise ValueError('Non-finite JSON decimal')
        text = str(value)
        return text if any(ch in text for ch in '.eE') else text + '.0'
    if isinstance(value, dict):
        return '{' + ','.join(_write(key) + ':' + _write(item) for key, item in value.items()) + '}'
    if isinstance(value, list):
        return '[' + ','.join(_write(item) for item in value) + ']'
    return json.dumps(value, ensure_ascii=False, separators=(',', ':'), allow_nan=False)


class _Marshaller:
    """JSON serializer with canonical schema data-field names."""
    def marshal(self, aObject, aRegistry) -> str:
        with wire_format("json"):
            return _write(AIsSmartDataObjectDataTree.toVariantData(aObject, aRegistry))

class _Unmarshaller:
    """JSON parser with duplicate-member detection."""
    def unmarshal(self, aText: str, aReadContract: type, aRegistry, aDynamicSchemaHandlingKind=Handling.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION):
        aRegistry = aDynamicSchemaHandlingKind.selectRegistry(aRegistry)
        with wire_format("json"):
            return AIsSmartDataObjectFactory.fromData(aReadContract, self._parse(aText), aRegistry)

    def unmarshalVariant(self, aText, aIdentity, aRegistry, aDynamicSchemaHandlingKind=Handling.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION):
        from eu.algites.lib.data.smartdataobject.impl.common.ais_variant_smart_data_objects import AIsVariantSmartDataObjects
        aRegistry = aDynamicSchemaHandlingKind.selectRegistry(aRegistry)
        with wire_format("json"):
            return AIsVariantSmartDataObjects.fromData(aIdentity, self._parse(aText), aRegistry)

    @staticmethod
    def _parse(aText):
        if len(aText) > 8_000_000: raise ValueError('JSON input size limit exceeded')
        def unique(pairs):
            result = {}
            for key, value in pairs:
                if key in result: raise ValueError('Duplicate JSON property: ' + key)
                result[key] = value
            return result
        data = json.loads(aText, object_pairs_hook=unique, parse_float=Decimal,
                          parse_constant=lambda value: (_ for _ in ()).throw(ValueError('Non-finite JSON number')))
        return data

class AIcJsonFormatBindingProvider:
    """Service-discoverable JSON provider; does not depend on legacy runtime."""
    def getFormatId(self) -> str: return 'JSON'
    def getProviderId(self) -> str: return 'algites-json'
    def resolveMetadata(self, aMetadata):
        for owner in aMetadata.getImplementationClass().__mro__:
            schema = owner.__dict__.get('__json_schema__')
            if schema is not None: return _JsonMetadata(schema)
        return None
    def createMarshaller(self): return _Marshaller()
    def createUnmarshaller(self): return _Unmarshaller()
