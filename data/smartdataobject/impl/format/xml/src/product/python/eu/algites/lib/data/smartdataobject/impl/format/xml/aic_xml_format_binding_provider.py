"""Independent XML format binding, with QName-aware and hardened XML parsing.

This module deliberately does not depend on the legacy XML SmartDataObject
implementations or their generated concrete-type maps. Nested implementation
selection belongs to the purpose-scoped SDO binding registry.
"""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_metadata import AIiSmartDataObjectFormatBindingMetadata
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider import AIiSmartDataObjectFormatBindingProvider
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_marshaller import AIiSmartDataObjectMarshaller
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_unmarshaller import AIiSmartDataObjectUnmarshaller
from eu.algites.lib.data.smartdataobject.impl.common.wire_format import wire_format
from eu.algites.lib.data.smartdataobject.impl.common.ain_unmarshalling_dynamic_schema_handling_kind import AInUnmarshallingDynamicSchemaHandlingKind as Handling

from collections.abc import Mapping, Sequence
from dataclasses import dataclass
from decimal import Decimal
from enum import Enum
from typing import Any, get_args, get_origin
import re
from io import StringIO
import xml.etree.ElementTree as ET

from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_choice import choice_contract, choice_variants, variant_fields, transparent_field
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_factory import (AIsSmartDataObjectFactory, resolve_effective_return_type)

_XSI = 'http://www.w3.org/2001/XMLSchema-instance'
ET.register_namespace('xsi', _XSI)
_MAX_LENGTH = 8_000_000
_MAX_DEPTH = 128


def _qualified(namespace: str, local: str) -> str:
    """Return an ElementTree expanded QName, preserving the no-namespace case."""
    return f'{{{namespace}}}{local}' if namespace else local


@dataclass(frozen=True)
class _XmlField:
    """Resolved XML field location, independent of SDO value type."""
    namespace: str
    local_name: str
    is_attribute: bool
    collection_item_element_name: str = ""
    collection_item_element_namespace: str = ""


@dataclass(frozen=True)
class _XmlMetadata(AIiSmartDataObjectFormatBindingMetadata):
    """One XML provider contribution for a concrete SDO implementation."""
    namespace: str
    root_name: str
    fields: Mapping[str, _XmlField]
    type_name: str | None = None
    declared_type_name: str | None = None

    def getFormatId(self) -> str:
        """Return the stable built-in format code."""
        return 'XML'

    def getProviderId(self) -> str:
        """Return the stable provider identifier."""
        return 'algites-xml'


def _metadata(binding: Any) -> _XmlMetadata:
    """Require the XML contribution attached by metadata discovery."""
    result = binding.getMetadata().getFormatBinding('XML', 'algites-xml')
    if not isinstance(result, _XmlMetadata):
        raise ValueError('Missing XML binding metadata for ' + repr(binding.getImplementationClass()))
    return result


from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.smartdataobject.aii_typed_smart_data_object import AIiTypedSmartDataObject
from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
from eu.algites.lib.data.dataobject.aii_variant_data_object import AIiVariantDataObject
from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_data_tree import AIsSmartDataObjectDataTree
from eu.algites.lib.data.smartdataobject.impl.common.ais_variant_smart_data_objects import AIsVariantSmartDataObjects

_VARIANT_NS = 'https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/impl/format/xml/variant-value_1.xsd'
_XS = 'http://www.w3.org/2001/XMLSchema'
ET.register_namespace('av', _VARIANT_NS)
ET.register_namespace('xs', _XS)


def _parse_xml(aText):
    """Expand QName-valued xsi:type attributes using the scope of each element."""
    locScopes = [{'xml': 'http://www.w3.org/XML/1998/namespace'}]
    locPending = {}
    locParser = ET.iterparse(StringIO(aText), events=('start-ns', 'start', 'end'))
    for locEvent, locNode in locParser:
        if locEvent == 'start-ns':
            locPrefix, locNamespace = locNode
            locPending[locPrefix] = locNamespace
        elif locEvent == 'start':
            locScope = {**locScopes[-1], **locPending}
            locPending.clear()
            locScopes.append(locScope)
            locType = locNode.get(_qualified(_XSI, 'type'))
            if locType is not None:
                locParts = locType.strip().split(':')
                if any(re.search(r'[{}\s]', locPart) for locPart in locParts):
                    raise ValueError('Invalid variant XML xsi:type QName: ' + locType)
                if len(locParts) == 1 and locParts[0]:
                    locNamespace = locScope.get('', '')
                elif len(locParts) == 2 and all(locParts) and locParts[0] in locScope:
                    locNamespace = locScope[locParts[0]]
                else:
                    raise ValueError('Invalid variant XML xsi:type QName: ' + locType)
                locNode.set(_qualified(_XSI, 'type'), _qualified(locNamespace, locParts[-1]))
        else:
            locScopes.pop()
    return locParser.root


def _variant_type(aElement, aNamespace, aLocalName):
    # QName values (not just attributes) must contribute namespace declarations.
    aElement.set(_qualified(_XSI, 'type'), ET.QName(aNamespace, aLocalName) if aNamespace else aLocalName)


def _typed_delegate(aObject):
    if isinstance(aObject, AIiVariantSmartDataObject):
        return aObject.getTypedObject()
    return aObject if isinstance(aObject, AIiTypedSmartDataObject) else None


def _concrete_xml_type(aObject, aRegistry):
    locTyped = _typed_delegate(aObject)
    locBinding = aRegistry.getBinding(type(locTyped)) if locTyped is not None else None
    locMetadata = locBinding.getMetadata().getFormatBinding('XML', 'algites-xml') if locBinding else None
    return locMetadata.type_name if isinstance(locMetadata, _XmlMetadata) else None


def _resolve_xml_type(aType, aRegistry):
    locCandidates = []
    for locBinding in aRegistry.getBindings() if aRegistry is not None else ():
        locMetadata = locBinding.getMetadata().getFormatBinding('XML', 'algites-xml')
        if (isinstance(locMetadata, _XmlMetadata) and locMetadata.type_name == aType
                and issubclass(locBinding.getImplementationClass(), AIiTypedSmartDataObject)):
            locCandidates.append(locBinding)
    if len(locCandidates) > 1:
        raise ValueError('Ambiguous XML type binding: ' + aType)
    return locCandidates[0] if locCandidates else None


def _variant_wire_data(aValue, aRegistry, aDeclaredObject=False):
    with wire_format("xml"):
        return AIsSmartDataObjectDataTree.toVariantWireData(
            aValue, aRegistry, lambda aObject: _concrete_xml_type(aObject, aRegistry) is not None,
            aDeclaredObject)


def _write_variant(aElement, aValue, aDepth=0, aDeclaredObject=False, aRegistry=None, aActive=None):
    if aActive is None:
        aActive = set()
    if aDepth > _MAX_DEPTH:
        raise ValueError('Variant XML nesting limit exceeded')
    if not aDeclaredObject and isinstance(aValue, AIcSmartDataObject):
        locType = _concrete_xml_type(aValue, aRegistry)
        locTyped = _typed_delegate(aValue)
        locBinding = _resolve_xml_type(locType, aRegistry)
        if locBinding is None or locBinding.getImplementationClass() is not type(locTyped):
            raise ValueError('XML type does not identify its registered implementation: ' + str(locType))
        locNamespace, locLocal = locType[1:].split('}', 1) if locType.startswith('{') else ('', locType)
        _variant_type(aElement, locNamespace, locLocal)
        _encode(locTyped, aElement, aRegistry, aActive, aDepth)
    elif isinstance(aValue, dict):
        # The declared open business object can have an anonymous XSD complex type.
        # An unrelated named xsi:type cannot override that declaration.
        if not aDeclaredObject:
            _variant_type(aElement, _VARIANT_NS, 'VariantObject')
        for locKey, locItem in aValue.items():
            locField = ET.SubElement(aElement, _qualified(_VARIANT_NS, 'field'), {'name': locKey})
            _write_variant(ET.SubElement(locField, _qualified(_VARIANT_NS, 'value')), locItem, aDepth + 1, False, aRegistry, aActive)
    elif aDeclaredObject:
        raise ValueError('Expected variant XML object')
    elif isinstance(aValue, list):
        _variant_type(aElement, _VARIANT_NS, 'VariantArray')
        for locItem in aValue:
            _write_variant(ET.SubElement(aElement, _qualified(_VARIANT_NS, 'item')), locItem, aDepth + 1, False, aRegistry, aActive)
    elif aValue is None:
        aElement.set(_qualified(_XSI, 'nil'), 'true')
    else:
        if isinstance(aValue, str): locType = 'string'
        elif isinstance(aValue, bool): locType = 'boolean'
        elif isinstance(aValue, int): locType = 'integer'
        elif isinstance(aValue, (Decimal, float)): locType = 'decimal'
        else: raise TypeError('Unsupported variant XML value')
        _variant_type(aElement, _XS, locType)
        if locType == 'decimal':
            locDecimal = Decimal(str(aValue))
            if not locDecimal.is_finite():
                raise ValueError('Non-finite variant XML decimal')
            aElement.text = format(locDecimal, 'f')
        else:
            aElement.text = _scalar(aValue)


def _validate_variant_attributes(aElement, aField=False):
    locAllowed = {'name'} if aField else {
        _qualified(_XSI, locName) for locName in ('type', 'nil', 'schemaLocation', 'noNamespaceSchemaLocation')}
    if aElement.attrib.keys() - locAllowed:
        raise ValueError('Unexpected variant XML attribute')


def _variant_has_text(aElement):
    return bool((aElement.text or '').strip() or any((locChild.tail or '').strip() for locChild in aElement))


def _variant_boolean(aText):
    locText = aText.strip()
    if locText in ('true', '1'):
        return True
    if locText in ('false', '0'):
        return False
    raise ValueError('Invalid variant XML boolean: ' + aText)


def _read_variant(aElement, aDepth=0, aDeclaredObject=False, aRegistry=None):
    if aDepth > _MAX_DEPTH:
        raise ValueError('Variant XML nesting limit exceeded')
    locType = aElement.get(_qualified(_XSI, 'type'))
    if locType is not None and locType not in (
            _qualified(_VARIANT_NS, 'VariantObject'), _qualified(_VARIANT_NS, 'VariantArray'),
            *(_qualified(_XS, locName) for locName in ('string', 'integer', 'decimal', 'boolean'))):
        locBinding = None if aDeclaredObject else _resolve_xml_type(locType, aRegistry)
        if locBinding is None:
            raise ValueError('Unknown or incompatible variant XML xsi:type: ' + str(locType))
        locNil = aElement.get(_qualified(_XSI, 'nil'))
        if locNil is not None and _variant_boolean(locNil):
            _validate_variant_attributes(aElement)
            if len(aElement) or aElement.text:
                raise ValueError('Nilled variant XML value has content')
            return None
        locObject = AIsSmartDataObjectFactory.fromBindingData(
            locBinding, _decode(aElement, locBinding, aRegistry, aDepth), aRegistry)
        if not isinstance(locObject, AIiTypedSmartDataObject) or not locObject.is_DeeplyByEffectiveValuesValid():
            raise ValueError('Invalid typed variant XML value: ' + locType)
        return AIsVariantSmartDataObjects.create(None, locObject)
    _validate_variant_attributes(aElement)
    locNil = aElement.get(_qualified(_XSI, 'nil'))
    if locNil is not None and _variant_boolean(locNil):
        if len(aElement) or aElement.text:
            raise ValueError('Nilled variant XML value has content')
        return None
    locObject = (locType is None and aDeclaredObject) or locType == _qualified(_VARIANT_NS, 'VariantObject')
    if aDeclaredObject and not locObject:
        raise ValueError('Expected variant XML object')
    if locObject:
        if _variant_has_text(aElement):
            raise ValueError('Unexpected variant XML object text')
        locResult = {}
        for locChild in aElement:
            _validate_variant_attributes(locChild, True)
            if (locChild.tag != _qualified(_VARIANT_NS, 'field') or 'name' not in locChild.attrib
                    or len(locChild) != 1 or locChild[0].tag != _qualified(_VARIANT_NS, 'value')
                    or _variant_has_text(locChild)):
                raise ValueError('Invalid variant XML field')
            locName = locChild.attrib['name']
            if locName in locResult:
                raise ValueError('Duplicate variant XML field')
            locResult[locName] = _read_variant(locChild[0], aDepth + 1, aRegistry=aRegistry)
        return locResult
    if locType == _qualified(_VARIANT_NS, 'VariantArray'):
        if _variant_has_text(aElement) or any(locChild.tag != _qualified(_VARIANT_NS, 'item') for locChild in aElement):
            raise ValueError('Invalid variant XML array')
        return [_read_variant(locChild, aDepth + 1, aRegistry=aRegistry) for locChild in aElement]
    if len(aElement):
        raise ValueError('Variant scalar contains elements')
    locText = aElement.text or ''
    if locType == _qualified(_XS, 'string'):
        return locText
    if locType == _qualified(_XS, 'boolean'):
        return _variant_boolean(locText)
    if locType == _qualified(_XS, 'integer'):
        if not re.fullmatch(r'[+-]?[0-9]+', locText.strip()):
            raise ValueError('Invalid variant XML integer')
        return int(locText.strip())
    if locType == _qualified(_XS, 'decimal'):
        if not re.fullmatch(r'[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)', locText.strip()):
            raise ValueError('Invalid variant XML decimal')
        return Decimal(locText.strip())
    raise ValueError('Unknown variant XML xsi:type: ' + str(locType))


def _variant_scalar(requested):
    return requested in (AIiVariantScalar, AIiVariantValue) or any(_variant_scalar(part) for part in get_args(requested))

def _variant_root(root, identity, registry):
    if root.tag != _qualified(_VARIANT_NS, 'variant'): raise ValueError('Expected canonical variant XML root')
    with wire_format("xml"):
        locData = _read_variant(root, aDeclaredObject=root.get(_qualified(_XSI, 'type')) is None, aRegistry=registry)
        if isinstance(locData, AIiVariantSmartDataObject):
            locIdentity = locData.getSchemaIdentity()
            if identity is not None and (locIdentity is None or
                    (identity.schema_id, identity.schema_version) != (locIdentity.schema_id, locIdentity.schema_version)):
                raise ValueError('Conflicting variant schema identities')
            return locData
        if not isinstance(locData, dict):
            raise ValueError('Expected canonical variant XML root')
        return AIsVariantSmartDataObjects.fromData(identity, locData, registry)


def _scalar(value: Any) -> str:
    """Encode scalar values without Python-specific True/False lexical forms."""
    if isinstance(value, Enum):
        if not callable(getattr(value, 'code', None)):
            raise ValueError('XML enum must implement code(): ' + repr(type(value)))
        value = value.code()
    if isinstance(value, bool):
        return 'true' if value else 'false'
    if isinstance(value, (str, int, float, Decimal, AIcUri)):
        return str(value)
    raise TypeError('Unsupported XML scalar: ' + repr(type(value)))


def _encode(node: AIcSmartDataObject, element: ET.Element, registry: Any,
            active: set[int], depth: int) -> None:
    """Render a registered SDO, refusing cycles and excessive nesting."""
    if depth > _MAX_DEPTH or id(node) in active:
        raise ValueError('XML SDO cycle or nesting limit exceeded')
    active.add(id(node))
    try:
        binding = registry.getBinding(type(node))
        if binding is None:
            raise ValueError('Unregistered XML SDO implementation: ' + repr(type(node)))
        xml = _metadata(binding)
        raw = node.getRawValues()
        for field in binding.getMetadata().getFields():
            semantic = field.getSemanticFieldName()
            if semantic not in raw:
                continue
            location = xml.fields.get(semantic)
            namespace = location.namespace if location else ''
            local = location.local_name if location and location.local_name else field.getDataFieldName()
            qualified = _qualified(namespace, local)
            value = raw[semantic]
            if field.isEmbedded('xml'):
                if value is None:
                    continue
                if choice_contract(value) is not None:
                    _encode_choice(value, element, registry, active, depth + 1)
                    continue
                if isinstance(value, (list, tuple, AIiBoundedList, AIiBoundedSet)) and all(choice_contract(item) is not None for item in value):
                    for item in value:
                        _encode_choice(item, element, registry, active, depth + 1)
                    continue
            if location and location.is_attribute:
                if isinstance(value, (AIiVariantScalar, AIiVariantValue)): raise ValueError("Variant scalars require XML elements")
                if value is not None:
                    element.set(qualified, _scalar(value))
                continue
            parent = element
            if location and not field.isEmbedded('xml') and location.collection_item_element_name and value is not None:
                if not isinstance(value, (list, tuple, AIiBoundedList, AIiBoundedSet)):
                    raise ValueError("Wrapped XML field must be a collection")
                parent = ET.SubElement(element, qualified)
                qualified = _qualified(location.collection_item_element_namespace, location.collection_item_element_name)
            for item in value if isinstance(value, (list, tuple, AIiBoundedList, AIiBoundedSet)) else (value,):
                child = ET.SubElement(parent, qualified)
                if item is None:
                    child.set(_qualified(_XSI, 'nil'), 'true')
                elif choice_contract(item) is not None:
                    _encode_choice(item, child, registry, active, depth + 1)
                elif isinstance(item, AIiVariantValue):
                    _write_variant(child, _variant_wire_data(item, registry), depth + 1, False, registry, active)
                elif isinstance(item, AIiVariantScalar):
                    _write_variant(child, item.toWireValue(), depth + 1, False, registry, active)
                elif isinstance(item, AIiVariantSmartDataObject):
                    _write_variant(child, _variant_wire_data(item, registry, True), depth + 1, True, registry, active)
                elif isinstance(item, AIcSmartDataObject):
                    _encode(item, child, registry, active, depth + 1)
                else:
                    child.text = _scalar(item)
    finally:
        active.remove(id(node))


def _choice_wire(aVariant, aDefinition, aGetter):
    return AIsAnnotationRegistry.getDeclaredAnnotation(aGetter, AIaDataObjectFieldXmlSchema)


def _encode_choice(aValue, aParent, aRegistry, aActive, aDepth):
    if aDepth > _MAX_DEPTH or id(aValue) in aActive:
        raise ValueError('XML CHOICE cycle or nesting limit exceeded')
    aActive.add(id(aValue))
    try:
        typ = type(aValue)
        if getattr(AIsAnnotationRegistry.getDeclaredAnnotation(typ, AIaDataObjectFieldXmlSchema), 'embedded', False):
            _, getter = transparent_field(typ)
            text = _scalar(getter(aValue))
            if len(aParent):
                aParent[-1].tail = (aParent[-1].tail or '') + text
            else:
                aParent.text = (aParent.text or '') + text
            return
        for definition, getter in variant_fields(typ):
            item = getter(aValue)
            if item is None and definition.presence.name != 'REQUIRED':
                continue
            wire = _choice_wire(typ, definition, getter)
            if wire is None:
                raise ValueError('Missing XML CHOICE branch binding: ' + definition.dataFieldName)
            for value in item if isinstance(item, (list, tuple, AIiBoundedList, AIiBoundedSet)) else (item,):
                child = ET.SubElement(aParent, _qualified(wire.namespace, wire.namespace_local_name or definition.dataFieldName))
                if value is None:
                    child.set(_qualified(_XSI, 'nil'), 'true')
                elif isinstance(value, AIiVariantValue):
                    _write_variant(child, _variant_wire_data(value, aRegistry), aDepth + 1, False, aRegistry, aActive)
                elif isinstance(value, AIiVariantScalar):
                    _write_variant(child, value.toWireValue(), aDepth + 1, False, aRegistry, aActive)
                elif isinstance(value, AIiVariantSmartDataObject):
                    _write_variant(child, _variant_wire_data(value, aRegistry, True), aDepth + 1, True, aRegistry, aActive)
                elif isinstance(value, AIcSmartDataObject):
                    _encode(value, child, aRegistry, aActive, aDepth + 1)
                else:
                    child.text = _scalar(value)
    finally:
        aActive.remove(id(aValue))


def _decode_choice(aParent, aContract, aRepeated, aBinding, aField, aRegistry, aDepth):
    """Collect direct CHOICE particles in document order, including text nodes."""
    from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_choice import variant_return_type
    known = {}
    text_variant = False
    for variant in choice_variants(aContract):
        if getattr(AIsAnnotationRegistry.getDeclaredAnnotation(variant, AIaDataObjectFieldXmlSchema), 'embedded', False):
            transparent_field(variant)
            if text_variant: raise ValueError('Ambiguous XML text CHOICE alternatives')
            text_variant = True
            continue
        for definition, getter in variant_fields(variant):
            wire = _choice_wire(variant, definition, getter)
            if wire is None: continue
            tag = _qualified(wire.namespace, wire.namespace_local_name or definition.dataFieldName)
            candidate = (definition.dataFieldName, variant_return_type(variant, getter))
            if tag in known and known[tag] != candidate:
                raise ValueError('Ambiguous XML CHOICE QName: ' + tag)
            known[tag] = candidate
    items = []
    def text(value):
        if text_variant and value is not None and value != '':
            items.append(value)
    text(aParent.text)
    for child in aParent:
        if child.tag in known:
            name, typ = known[child.tag]
            nested = _read_contract(typ)
            if nested in (AIiVariantDataObject, AIiVariantSmartDataObject) or _variant_scalar(typ):
                value = _read_variant(child, aDepth + 1, nested in (AIiVariantDataObject, AIiVariantSmartDataObject), aRegistry)
            elif child.attrib.get(_qualified(_XSI, 'nil')) in ('true', '1'):
                value = None
            elif nested is not None:
                value = _decode(child, aRegistry.resolveBinding(nested, aBinding, aField.getSemanticFieldName()), aRegistry, aDepth + 1)
            else:
                value = child.text or ''
            items.append({name: [value] if _repeated(typ) else value})
        text(child.tail)
    if aRepeated:
        return items
    if not items:
        return None
    if len(items) == 1:
        return items[0]
    result = {}
    for item in items:
        if not isinstance(item, dict):
            raise ValueError('Multiple particles for non-repeated XML CHOICE')
        for name, value in item.items():
            if name in result:
                if not isinstance(result[name], list) or not isinstance(value, list):
                    raise ValueError('Repeated XML CHOICE field: ' + name)
                result[name].extend(value)
            else: result[name] = value
    return result


def _read_contract(value_type: Any) -> type | None:
    """Find the declared SDO read contract, including typed collections."""
    if isinstance(value_type, type):
        return value_type if issubclass(value_type, AIiDataObject) or choice_variants(value_type) else None
    return next((found for part in get_args(value_type)
                 if (found := _read_contract(part)) is not None), None)


def _repeated(value_type: Any) -> bool:
    """Determine whether the effective getter declares a collection."""
    origin = get_origin(value_type)
    return origin in (list, tuple, set, frozenset) or (
        isinstance(origin, type) and issubclass(origin, (AIiBoundedList, AIiBoundedSet))) or (
        isinstance(value_type, type) and issubclass(value_type, (AIiBoundedList, AIiBoundedSet)))


def _decode(element: ET.Element, binding: Any, registry: Any, depth: int) -> dict[str, Any]:
    """Decode an XML element using only the selected binding and its field metadata."""
    if depth > _MAX_DEPTH:
        raise ValueError('XML SDO nesting limit exceeded')
    result: dict[str, Any] = {}
    xml = _metadata(binding)
    for field in binding.getMetadata().getFields():
        location = xml.fields.get(field.getSemanticFieldName())
        namespace = location.namespace if location else ''
        local = location.local_name if location and location.local_name else field.getDataFieldName()
        tag = _qualified(namespace, local)
        if location and location.is_attribute:
            if tag in element.attrib:
                result[field.getDataFieldName()] = element.attrib[tag]
            continue
        requested_type = resolve_effective_return_type(field, registry, binding.getImplementationClass())
        contract = _read_contract(requested_type)
        if contract is not None and choice_variants(contract) and field.isEmbedded('xml'):
            value = _decode_choice(element, contract, _repeated(requested_type), binding, field, registry, depth)
            if _repeated(requested_type):
                if value: result[field.getDataFieldName()] = value
            elif isinstance(value, dict):
                if result.keys() & value.keys(): raise ValueError('Colliding embedded XML CHOICE')
                result.update(value)
            elif value is not None:
                raise ValueError('Scalar embedded XML CHOICE requires a collection or wrapper')
            continue
        children = [child for child in element if child.tag == tag]
        if not children:
            continue
        if location and not field.isEmbedded('xml') and location.collection_item_element_name:
            if len(children) != 1 or not _repeated(requested_type):
                raise ValueError("Invalid XML collection wrapper: " + local)
            wrapper = children[0]
            if wrapper.attrib.get(_qualified(_XSI, "nil")) in ("true", "1"):
                result[field.getDataFieldName()] = None
                continue
            item_tag = _qualified(location.collection_item_element_namespace, location.collection_item_element_name)
            children = list(wrapper)
            if any(child.tag != item_tag for child in children):
                raise ValueError("Unexpected XML collection item: " + local)
        contract = _read_contract(requested_type)
        values: list[Any] = []
        for child in children:
            if contract in (AIiVariantDataObject, AIiVariantSmartDataObject) or _variant_scalar(requested_type):
                values.append(_read_variant(child, depth + 1, contract in (AIiVariantDataObject, AIiVariantSmartDataObject), registry))
            elif child.attrib.get(_qualified(_XSI, 'nil')) in ('true', '1'):
                values.append(None)
            elif contract is not None and choice_variants(contract):
                values.append(_decode_choice(child, contract, False, binding, field, registry, depth))
            elif contract is not None:
                nested_binding = registry.resolveBinding(contract, binding, field.getSemanticFieldName())
                values.append(_decode(child, nested_binding, registry, depth + 1))
            else:
                if len(child):
                    raise ValueError('Unexpected nested XML structure for scalar field: ' + local)
                values.append(child.text if child.text is not None else '')
        if _repeated(requested_type):
            result[field.getDataFieldName()] = values
        elif len(values) == 1:
            result[field.getDataFieldName()] = values[0]
        else:
            raise ValueError('Repeated XML element for scalar field: ' + local)
    return result


class _Marshaller(AIiSmartDataObjectMarshaller):
    """Format-specific XML encoder."""

    def marshal(self, aObject: object, aRegistry: object) -> str:
        """Serialize a registered SDO to an XML document."""
        if not isinstance(aObject, AIcSmartDataObject):
            raise TypeError('Expected an independent SmartDataObject instance')
        if isinstance(aObject, AIiVariantSmartDataObject):
            root = ET.Element(_qualified(_VARIANT_NS, 'variant'))
            with wire_format("xml"):
                _write_variant(root, _variant_wire_data(aObject, aRegistry), aRegistry=aRegistry)
            return ET.tostring(root, encoding='unicode')
        binding = aRegistry.getBinding(type(aObject))
        if binding is None:
            raise ValueError('Root SDO implementation is not registered')
        schema = _metadata(binding)
        root = ET.Element(_qualified(schema.namespace, schema.root_name))
        _encode(aObject, root, aRegistry, set(), 0)
        return ET.tostring(root, encoding='unicode', short_empty_elements=True)


class _Unmarshaller(AIiSmartDataObjectUnmarshaller):
    """Format-specific XML decoder with DTD/external-entity rejection."""

    def unmarshal(self, aText: str, aReadContract: type, aRegistry: object, aDynamicSchemaHandlingKind: Handling=Handling.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> AIcSmartDataObject:
        """Decode a rooted XML document via registered implementation bindings."""
        aRegistry = aDynamicSchemaHandlingKind.selectRegistry(aRegistry)
        if not isinstance(aText, str) or len(aText) > _MAX_LENGTH:
            raise ValueError('Invalid XML input or size limit exceeded')
        if re.search(r'<!\s*(?:DOCTYPE|ENTITY)\b', aText, re.IGNORECASE):
            raise ValueError('XML DTD and entity declarations are forbidden')
        root = _parse_xml(aText)
        if aReadContract in (AIiVariantDataObject, AIiVariantSmartDataObject):
            return _variant_root(root, None, aRegistry)
        binding = aRegistry.resolveBinding(aReadContract)
        schema = _metadata(binding)
        expected = _qualified(schema.namespace, schema.root_name)
        if root.tag != expected:
            raise ValueError('Unexpected XML root QName: ' + str(root.tag))
        with wire_format("xml"):
            return AIsSmartDataObjectFactory.fromBindingData(
                binding, _decode(root, binding, aRegistry, 0), aRegistry)


    def unmarshalVariant(self, aText: str, aIdentity: object, aRegistry: object, aDynamicSchemaHandlingKind: Handling=Handling.SCHEMA_BINDING_PER_UNMARSHALLING_OPERATION) -> object:
        registry = aDynamicSchemaHandlingKind.selectRegistry(aRegistry)
        if not isinstance(aText, str) or len(aText) > _MAX_LENGTH or re.search(r'<!\s*(?:DOCTYPE|ENTITY)\b', aText, re.IGNORECASE):
            raise ValueError('Invalid or unsafe XML input')
        return _variant_root(_parse_xml(aText), aIdentity, registry)


class AIcXmlFormatBindingProvider(AIiSmartDataObjectFormatBindingProvider):
    """XML Schema annotation provider, independently discoverable via entry points."""

    def getFormatId(self) -> str:
        """Return the stable XML format code."""
        return 'XML'

    def getProviderId(self) -> str:
        """Return the stable XML provider code."""
        return 'algites-xml'

    def resolveMetadata(self, aMetadata: object) -> _XmlMetadata | None:
        """Merge schema and per-field XML annotations across the full class MRO."""
        schema = None
        locNamedType = None
        fields: dict[str, _XmlField] = {}
        for owner in reversed(aMetadata.getImplementationClass().__mro__):
            declared_schema = AIsAnnotationRegistry.getDeclaredAnnotation(owner, AIaDataObjectXmlSchema)
            if declared_schema is not None:
                schema = declared_schema
                if (schema.definition_kind is AInXmlObjectDefinitionKind.TYPE
                        and schema.namespace_local_name):
                    locNamedType = _qualified(schema.namespace, schema.namespace_local_name)
            declared_fields = {}
            for name, getter in owner.__dict__.items():
                if name.startswith('get') and (AIsAnnotationRegistry.getDeclaredAnnotation(getter, AIaDataObjectFieldXmlSchema) is not None):
                    declared_fields[name[3:]] = AIsAnnotationRegistry.getDeclaredAnnotation(getter, AIaDataObjectFieldXmlSchema)
            for semantic, definition in declared_fields.items():
                fields[semantic] = _XmlField(
                    definition.namespace, definition.namespace_local_name,
                    definition.value_kind is AInXmlValueKind.ATTRIBUTE,
                    definition.collection_item_element_name, definition.collection_item_element_namespace)
        if schema is None and not fields:
            return None
        return _XmlMetadata(
            schema.namespace if schema else '',
            (schema.namespace_local_name if schema and schema.namespace_local_name
             else aMetadata.getImplementationClass().__name__),
            dict(fields),
            _qualified(schema.namespace, schema.namespace_local_name)
            if schema and schema.definition_kind is AInXmlObjectDefinitionKind.TYPE
            and schema.namespace_local_name else None,
            locNamedType)

    def createMarshaller(self) -> _Marshaller:
        """Create a stateless XML marshaller."""
        return _Marshaller()

    def createUnmarshaller(self) -> _Unmarshaller:
        """Create a stateless XML unmarshaller."""
        return _Unmarshaller()
