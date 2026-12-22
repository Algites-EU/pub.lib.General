"""Metadata-bound XML SDO text renderer; not the diagnostic graph dialect.

The renderer emits the XMLDEFS QNames known to the XML binding provider and
honors virtual raw/effective views. This does *not* replace schema validation:
the existing field-order annotation and inherited TYPE/ELEMENT contracts control
ordering and polymorphic output. Incomplete SDOs may still produce XSD-incomplete XML.
"""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema

from collections.abc import Mapping, Sequence
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_choice import choice_contract, variant_fields, transparent_field
from typing import get_args
from decimal import Decimal
from enum import Enum
from math import isfinite
from uuid import UUID
from datetime import date, datetime, time
import re
import xml.etree.ElementTree as ET

from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as VM
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject

_XSI = 'http://www.w3.org/2001/XMLSchema-instance'
_NCNAME = re.compile(r'[A-Za-z_][A-Za-z0-9_.-]*\Z')


def _check_xml(value: str) -> str:
    """Reject characters forbidden by XML 1.0 before ElementTree serializes."""
    if any(not (ord(c) in (9, 10, 13) or 32 <= ord(c) <= 0xD7FF or
                0xE000 <= ord(c) <= 0xFFFD or 0x10000 <= ord(c) <= 0x10FFFF)
           for c in value):
        raise ValueError('Invalid XML 1.0 character in SDO value')
    return value


def _qname(namespace: str, local: str) -> str:
    """Construct a qualified ElementTree name, failing on ambiguous local parts."""
    if not isinstance(local, str) or not _NCNAME.fullmatch(local):
        raise ValueError('Invalid or unsupported XML QName local name: ' + repr(local))
    return '{' + namespace + '}' + local if namespace else local


def _metadata(node: AIcSmartDataObject):
    """Require the XML format provider's resolved per-class QName contribution."""
    if not any(AIsAnnotationRegistry.isDeclaredAnnotationPresent(owner, AIaDataObjectXmlSchema) for owner in type(node).__mro__):
        raise ValueError('Missing XML root declaration for ' + type(node).__name__)
    metadata = node._metadata()
    contribution = metadata.getFormatBinding('XML', 'algites-xml')
    if contribution is None:
        raise ValueError('Missing XML schema binding metadata for ' + type(node).__name__)
    return metadata, contribution


def _declaration(implementation: type, kind: AInXmlObjectDefinitionKind):
    """Find the most-derived annotated XML declaration without adding metadata."""
    selected_owner = None
    selected = None
    for owner in reversed(implementation.__mro__):
        schema = AIsAnnotationRegistry.getDeclaredAnnotation(owner, AIaDataObjectXmlSchema)
        if schema is None or schema.definition_kind is not kind:
            continue
        if selected_owner is None or issubclass(owner, selected_owner):
            selected_owner, selected = owner, schema
        elif not issubclass(selected_owner, owner) and (
                selected.namespace, selected.namespace_local_name) != (
                schema.namespace, schema.namespace_local_name):
            raise ValueError(f'Ambiguous XML {kind.name} declarations on {implementation.__name__}')
    return selected_owner, selected


def _nested_contract(return_type):
    """Find the inherited XML DataObject interface behind an optional collection."""
    if isinstance(return_type, type):
        return return_type if issubclass(return_type, AIiDataObject) else None
    for parameter in get_args(return_type):
        found = _nested_contract(parameter)
        if found is not None:
            return found
    return None


def _polymorphic_element(element: ET.Element, node: AIcSmartDataObject,
                         declared_contract: type | None) -> None:
    """Apply existing substitution element QName or inherited TYPE as xsi:type."""
    if declared_contract is None or not isinstance(node, declared_contract):
        return
    declared_owner, declared_element = _declaration(declared_contract, AInXmlObjectDefinitionKind.ELEMENT)
    if declared_element is not None:
        actual_owner, actual_element = _declaration(type(node), AInXmlObjectDefinitionKind.ELEMENT)
        if (actual_element is not None and actual_owner is not declared_owner
                and issubclass(actual_owner, declared_owner)):
            element.tag = _qname(actual_element.namespace, actual_element.namespace_local_name)
            return
    declared_owner, declared_type = _declaration(declared_contract, AInXmlObjectDefinitionKind.TYPE)
    actual_owner, actual_type = _declaration(type(node), AInXmlObjectDefinitionKind.TYPE)
    if (declared_type is not None and actual_type is not None and
            issubclass(actual_owner, declared_owner) and
            (actual_type.namespace, actual_type.namespace_local_name) !=
            (declared_type.namespace, declared_type.namespace_local_name)):
        element.set(_qname(_XSI, 'type'),
                    ET.QName(actual_type.namespace, actual_type.namespace_local_name)
                    if actual_type.namespace else actual_type.namespace_local_name)


def _scalar(value) -> str:
    """Use XML lexical values, not Python booleans or enum constant labels."""
    if isinstance(value, Enum):
        if not callable(getattr(value, 'code', None)):
            raise ValueError('XML enum must implement code()')
        value = value.code()
    if isinstance(value, bool):
        return 'true' if value else 'false'
    if isinstance(value, float) and not isfinite(value):
        raise ValueError('Non-finite XML number')
    if isinstance(value, (datetime, date, time)):
        # XML Schema dateTime uses the ISO-8601 'T' separator, as in Java's
        # java.time lexical representation, not Python datetime.__str__.
        return _check_xml(value.isoformat())
    if isinstance(value, (str, int, float, Decimal, UUID, AIcUri)):
        return _check_xml(str(value))
    raise TypeError('Unsupported XML_XSD scalar: ' + repr(type(value)))


class AIcXmlXsdSdoStringRenderer(AIiSdoStringRenderer):
    """Serialize XMLDEFS-bound fields without creating synthetic graph references."""

    def __init__(self, aProfile):
        """Require an unmodified xml-xsd-1 category and XML format descriptor."""
        if (aProfile is None or aProfile.getId() != 'xml-xsd-1' or
                aProfile.getFormatTypeCode().upper() != 'XML'):
            raise ValueError('XSD XML renderer requires xml-xsd-1 profile')
        self._profile = aProfile

    def getTextFormatProfile(self):
        """Return the fixed XML_XSD profile associated with this renderer."""
        return self._profile

    def render(self, aObject: 'AIiSmartDataObject', aValueMode: 'AInSdoFieldValueLoadingMode', aReferenceMode: 'AInTextOutputObjectReferenceMode') -> str:
        """Render raw or effective snapshots, rejecting cycles and unsupported modes."""
        if not isinstance(aObject, AIcSmartDataObject):
            raise TypeError('XML_XSD requires an independent concrete SmartDataObject')
        if aValueMode not in (VM.RAW_VALUES, VM.EFFECTIVE_VALUES):
            raise ValueError('Invalid XML_XSD field-value mode')
        if aReferenceMode is not Ref.NO_REFERENCES or (
                hasattr(self._profile, 'isReferenceModeSupported') and
                not self._profile.isReferenceModeSupported(aReferenceMode)):
            raise ValueError('XML_XSD supports NO_REFERENCES only')
        _metadata(aObject)
        _, root_schema = _declaration(type(aObject), AInXmlObjectDefinitionKind.ELEMENT)
        if root_schema is None:
            _, type_schema = _declaration(type(aObject), AInXmlObjectDefinitionKind.TYPE)
            if type_schema is not None:
                raise ValueError('XML_XSD root requires ELEMENT declaration, not TYPE: '
                                 + type(aObject).__name__)
            raise ValueError('Missing XML root declaration for ' + type(aObject).__name__)
        root = ET.Element(_qname(root_schema.namespace, root_schema.namespace_local_name))
        active: set[int] = set()
        snapshots: dict[int, tuple[AIcSmartDataObject, Mapping]] = {}

        def encode_choice(node, element, depth):
            """Write one selected branch directly, preserving its declared QName."""
            if depth > 128 or id(node) in active:
                raise ValueError('XML_XSD cycle or nesting limit exceeded')
            active.add(id(node))
            try:
                annotation = AIsAnnotationRegistry.getDeclaredAnnotation(type(node), AIaDataObjectFieldXmlSchema)
                if annotation is not None and annotation.embedded:
                    _, getter = transparent_field(type(node))
                    text = _scalar(getter(node))
                    if len(element):
                        element[-1].tail = (element[-1].tail or '') + text
                    else:
                        element.text = (element.text or '') + text
                    return
                for definition, getter in variant_fields(type(node)):
                    name = definition.dataFieldName
                    item = getter(node)
                    if item is None and definition.presence.name != 'REQUIRED':
                        continue
                    descriptor = AIsAnnotationRegistry.getDeclaredAnnotation(getter, AIaDataObjectFieldXmlSchema)
                    if descriptor is None:
                        raise ValueError('Missing XML CHOICE branch binding: ' + name)
                    tag = _qname(descriptor.namespace, descriptor.namespace_local_name)
                    items = item if isinstance(item, Sequence) and not isinstance(item, (str, bytes, bytearray)) else (item,)
                    for value in items:
                        append_value(element, tag, value, None, depth + 1)
            finally:
                active.remove(id(node))

        def append_value(parent, tag, item, contract, depth):
            child = ET.SubElement(parent, tag)
            if item is None:
                child.set(_qname(_XSI, 'nil'), 'true')
            elif choice_contract(item) is not None:
                encode_choice(item, child, depth)
            elif isinstance(item, AIcSmartDataObject):
                _polymorphic_element(child, item, contract)
                encode(item, child, depth)
            else:
                child.text = _scalar(item)

        def encode(node, element, depth):
            """Populate a schema-mapped XML element from one virtual SDO view."""
            if depth > 128 or id(node) in active:
                raise ValueError('XML_XSD cycle or nesting limit exceeded')
            active.add(id(node))
            try:
                metadata, xml = _metadata(node)
                identity = id(node)
                if identity not in snapshots:
                    snapshots[identity] = (node, node._toMapping(aValueMode, False))
                snapshot = snapshots[identity][1]
                for field in metadata.getFields():
                    semantic = field.getSemanticFieldName()
                    if semantic not in snapshot:
                        continue
                    value = snapshot[semantic].getValueRepresentation()
                    descriptor = xml.fields.get(semantic)
                    if field.isEmbedded("xml"):
                        if value is None and field.isEmbedded("xml"):
                            continue
                        if choice_contract(value) is not None:
                            encode_choice(value, element, depth + 1)
                            continue
                        if isinstance(value, Sequence) and not isinstance(value, (str, bytes, bytearray)) and (
                                not value or all(choice_contract(item) is not None for item in value)):
                            for item in value:
                                encode_choice(item, element, depth + 1)
                            continue
                    namespace = descriptor.namespace if descriptor else ''
                    local = (descriptor.local_name if descriptor and descriptor.local_name
                             else field.getDataFieldName())
                    tag = _qname(namespace, local)
                    if descriptor and descriptor.is_attribute:
                        if value is None:
                            raise ValueError('Cannot encode null XML attribute: ' + local)
                        if isinstance(value, (Mapping, Sequence, AIcSmartDataObject)) and not isinstance(value, str):
                            raise TypeError('XML attribute must be scalar: ' + local)
                        element.set(tag, _scalar(value))
                    else:
                        items = (value if isinstance(value, Sequence) and not isinstance(value, (str, bytes, bytearray))
                                 else (value,))
                        parent = element
                        if descriptor and not field.isEmbedded("xml") and descriptor.collection_item_element_name and value is not None:
                            if not isinstance(value, Sequence) or isinstance(value, (str, bytes, bytearray)):
                                raise ValueError("Wrapped XML field must be a collection")
                            parent = ET.SubElement(element, tag)
                            tag = _qname(descriptor.collection_item_element_namespace, descriptor.collection_item_element_name)
                        for item in items:
                            append_value(parent, tag, item,
                                         _nested_contract(field.getEffectiveReturnType()), depth + 1)
            finally:
                active.remove(id(node))

        encode(aObject, root, 0)
        return ET.tostring(root, encoding='unicode', short_empty_elements=True)
