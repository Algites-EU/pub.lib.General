"""Namespace-qualified diagnostic XML rendering of cyclic and shared SDO graphs.

The diagnostic XML namespace and graph model are distinct from XSD-governed
wire marshalling. XML_XSD requires schema-binding metadata and is deliberately
not registered by this common-runtime factory.
"""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri

import math
import xml.etree.ElementTree as ET
from decimal import Decimal
from enum import Enum

from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as VM
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
from collections.abc import Mapping, Sequence, Set
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy



def _node_kind(source):
    """Identify graph nodes without depending on any other format package."""
    value = source._proxied_object if isinstance(source, AIcSmartDataObjectProxy) else source
    if isinstance(value, AIcSmartDataObject):
        return value, 'sdo'
    if isinstance(value, Mapping):
        return value, 'map'
    if isinstance(value, Sequence) and not isinstance(value, (str, bytes, bytearray)):
        return value, 'list'
    if isinstance(value, Set):
        return value, 'set'
    return value, None

_NS = 'https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/diagnostics_1.xsd'
ET.register_namespace('sdo', _NS)


def _tag(local):
    return '{' + _NS + '}' + local


def _valid_xml_characters(text):
    """Reject illegal XML 1.0 code points rather than emit invalid diagnostics."""
    if any(not (c in '\t\n\r' or '\x20' <= c <= '\ud7ff' or
                '\ue000' <= c <= '\ufffd' or '\U00010000' <= c <= '\U0010ffff') for c in text):
        raise ValueError('XML diagnostic contains an invalid XML 1.0 character')
    return text


class AIcXmlSdoStringRenderer(AIiSdoStringRenderer):
    """Encode graph nodes, fields, map entries and identity references as XML."""

    def getTextFormatProfile(self):
        """Return the immutable descriptor selected by the factory category."""
        return self._profile

    def __init__(self, aProfile):
        """Require the explicit diagnostic XML descriptor."""
        if aProfile is None or aProfile.getId() != 'xml-diagnostic-1' or aProfile.getFormatTypeCode().upper() != 'XML':
            raise ValueError('XML diagnostic renderer requires xml-diagnostic-1 profile')
        self._profile = aProfile

    def render(self, aObject: 'AIiSmartDataObject', aValueMode: 'AInSdoFieldValueLoadingMode', aReferenceMode: 'AInTextOutputObjectReferenceMode') -> str:
        """Emit a parseable, identity-aware XML document without SDO writes."""
        if aObject is None or aValueMode is None or aReferenceMode is None:
            raise TypeError('Object, value mode and reference mode are required')
        if aValueMode not in (VM.RAW_VALUES, VM.EFFECTIVE_VALUES):
            raise ValueError(f'Unknown value mode: {aValueMode}')
        if not self._profile.isReferenceModeSupported(aReferenceMode):
            raise ValueError(f'Unsupported XML reference mode: {aReferenceMode}')
        field_cache = {}

        def children(value, kind):
            if kind == 'sdo':
                ident = id(value)
                if ident not in field_cache:
                    field_cache[ident] = [(name, item.getValueRepresentation())
                                          for name, item in value._toMapping(aValueMode, False).items()]
                return field_cache[ident]
            if kind == 'map':
                return list(value.items())
            if kind == 'set':
                return [(None, item) for item in sorted(value, key=repr)]
            return [(None, item) for item in value]

        counts, scanned, active, cycles, nodes = {}, set(), set(), set(), {}

        def scan(source):
            value, kind = _node_kind(source)
            if kind is None:
                return
            ident = id(value)
            counts[ident] = counts.get(ident, 0) + 1
            nodes[ident] = value
            if ident in active:
                cycles.add(ident)
                return
            if ident in scanned:
                return
            scanned.add(ident)
            active.add(ident)
            try:
                for key, member in children(value, kind):
                    if kind == 'map':
                        scan(key)
                    scan(member)
            finally:
                active.remove(ident)

        scan(aObject)
        if aReferenceMode is Ref.NO_REFERENCES and cycles:
            raise ValueError('NO_REFERENCES cannot represent a cyclic SDO graph')
        if aReferenceMode is Ref.ALL_OBJECTS:
            referenced = set(counts)
        elif aReferenceMode is Ref.REPEATED_OBJECTS:
            referenced = {i for i, n in counts.items() if n > 1}
        elif aReferenceMode in (Ref.CYCLIC_REFERENCES_ONLY, Ref.OPTIMIZED_TEXT_OUTPUT_SIZE):
            referenced = set(cycles)
        else:
            referenced = set()
        assigned, rendering = {}, set()

        def scalar(value):
            if callable(getattr(value, 'code', None)):
                return scalar(value.code())
            if isinstance(value, Enum):
                return scalar(value.value if isinstance(value.value, (str, int)) else value.name)
            if value is None:
                return 'null', None
            if isinstance(value, bool):
                return 'boolean', 'true' if value else 'false'
            if isinstance(value, (str, AIcUri)):
                return 'string', _valid_xml_characters(str(value))
            if isinstance(value, int):
                return 'integer', str(value)
            if isinstance(value, Decimal):
                if not value.is_finite():
                    raise ValueError('Non-finite XML Decimal')
                return 'decimal', str(value)
            if isinstance(value, float):
                if not math.isfinite(value):
                    raise ValueError('Non-finite XML floating-point value')
                return 'float', repr(value)
            raise TypeError(f'Unsupported XML diagnostic scalar: {type(value).__name__}')

        def encode(source, preview=False):
            value, kind = _node_kind(source)
            if kind is None:
                datatype, text = scalar(value)
                node = ET.Element(_tag('value'), {'type': datatype})
                node.text = text
                return node
            ident = id(value)
            if not preview and ident in assigned:
                return ET.Element(_tag('ref'), {'target': assigned[ident]})
            if ident in rendering:
                if preview:
                    return ET.Element(_tag('ref'), {'target': 'cycle'})
                raise ValueError('Cycle without an XML identity target')
            attributes = {'kind': kind}
            if kind == 'sdo':
                attributes['type'] = _valid_xml_characters(type(value).__qualname__)
            if not preview and ident in referenced:
                attributes['id'] = 'id' + str(len(assigned) + 1)
                assigned[ident] = attributes['id']
            node = ET.Element(_tag('object'), attributes)
            rendering.add(ident)
            try:
                if kind == 'sdo':
                    for name, member in children(value, kind):
                        field = ET.SubElement(node, _tag('field'), {'name': _valid_xml_characters(name)})
                        field.append(encode(member, preview))
                elif kind == 'map':
                    for key, member in children(value, kind):
                        entry = ET.SubElement(node, _tag('entry'))
                        k = ET.SubElement(entry, _tag('key'))
                        k.append(encode(key, preview))
                        v = ET.SubElement(entry, _tag('value-container'))
                        v.append(encode(member, preview))
                else:
                    for _, member in children(value, kind):
                        item = ET.SubElement(node, _tag('item'))
                        item.append(encode(member, preview))
            finally:
                rendering.remove(ident)
            return node

        if aReferenceMode is Ref.OPTIMIZED_TEXT_OUTPUT_SIZE:
            for ident, incoming in counts.items():
                if ident in cycles or incoming <= 1:
                    continue
                estimated = len(ET.tostring(encode(nodes[ident], preview=True), encoding='unicode'))
                anchor = 'id' + str(len(referenced) + 1)
                cost = len(f' id="{anchor}"') + (incoming - 1) * len(f'<sdo:ref target="{anchor}" />')
                if (incoming - 1) * estimated > cost:
                    referenced.add(ident)

        root = ET.Element(_tag('graph'), {'version': '1'})
        root.append(encode(aObject))
        return ET.tostring(root, encoding='unicode', short_empty_elements=True)
