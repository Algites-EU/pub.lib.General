"""Native YAML-flow SDO renderer with YAML anchors, aliases and isolated snapshots.

YAML's JSON-compatible flow collection syntax is used to avoid a mandatory
third-party serializer dependency. YAML anchors, not JSON $id/$ref objects,
represent object identity. This is a renderer, not a schema-aware wire codec.
"""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri

import json
import math
from collections.abc import Mapping, Sequence, Set
from decimal import Decimal
from enum import Enum

from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as VM
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref


class AIcYamlSdoStringRenderer(AIiSdoStringRenderer):
    """Render SDO graphs as native YAML using reference-preserving aliases."""

    def getTextFormatProfile(self):
        """Return the immutable descriptor selected by the factory category."""
        return self._profile

    def __init__(self, aProfile):
        """Require a YAML text profile and retain its complete metadata."""
        if aProfile is None or aProfile.getFormatTypeCode().upper() != 'YAML':
            raise ValueError('YAML SDO renderer requires a YAML text profile')
        self._profile = aProfile

    @staticmethod
    def _node_kind(source):
        """Normalize read-only proxies and identify containers by identity."""
        from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
        from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
        if isinstance(source, AIcSmartDataObjectProxy):
            source = source._proxied_object
        if isinstance(source, AIcSmartDataObject):
            return source, 'sdo'
        if isinstance(source, Mapping):
            return source, 'map'
        if isinstance(source, Set) and not isinstance(source, (str, bytes, frozenset)):
            return source, 'set'
        if isinstance(source, (list, tuple)) or (isinstance(source, Sequence) and
                not isinstance(source, (str, bytes, bytearray))):
            return source, 'list'
        return source, None

    def render(self, aObject: 'AIiSmartDataObject', aValueMode: 'AInSdoFieldValueLoadingMode', aReferenceMode: 'AInTextOutputObjectReferenceMode') -> str:
        """Emit a YAML 1.2 flow document; reject cycles without aliases."""
        if aObject is None or aValueMode is None or aReferenceMode is None:
            raise TypeError('Object, value mode and reference mode are required')
        if aValueMode not in (VM.RAW_VALUES, VM.EFFECTIVE_VALUES):
            raise ValueError(f'Unsupported value mode: {aValueMode}')
        if self._profile.isReferenceModeSupported(aReferenceMode) is False:
            raise ValueError(f'Profile {self._profile.getId()} does not support {aReferenceMode}')
        diagnostic = self._profile.isDiagnostic()
        cache = {}

        def children(value, kind):
            if kind == 'sdo':
                ident = id(value)
                if ident not in cache:
                    cache[ident] = [(name, field.getValueRepresentation())
                                    for name, field in value._toMapping(aValueMode, False).items()]
                return cache[ident]
            if kind == 'map':
                return list(value.items())
            if kind == 'set':
                return [(None, item) for item in sorted(value, key=repr)]
            return [(None, item) for item in value]

        counts, scanned, active, cycles = {}, set(), set(), set()

        def scan(source):
            value, kind = self._node_kind(source)
            if kind is None:
                return
            ident = id(value)
            counts[ident] = counts.get(ident, 0) + 1
            if ident in active:
                cycles.add(ident)
                return
            if ident in scanned:
                return
            scanned.add(ident)
            active.add(ident)
            try:
                for key, child in children(value, kind):
                    if kind == 'map':
                        scan(key)
                    scan(child)
            finally:
                active.remove(ident)

        scan(aObject)
        if aReferenceMode is Ref.NO_REFERENCES and cycles:
            raise ValueError('NO_REFERENCES cannot represent a cyclic SDO graph')

        if aReferenceMode is Ref.ALL_OBJECTS:
            references = set(counts)
        elif aReferenceMode is Ref.REPEATED_OBJECTS:
            references = {ident for ident, count in counts.items() if count > 1}
        elif aReferenceMode in (Ref.CYCLIC_REFERENCES_ONLY, Ref.OPTIMIZED_TEXT_OUTPUT_SIZE):
            references = set(cycles)
        else:
            references = set()
        assigned = {}
        rendering = set()

        def scalar(value):
            if value is None:
                return 'null'
            if value is True:
                return 'true'
            if value is False:
                return 'false'
            if isinstance(value, (str, AIcUri)):
                return json.dumps(str(value), ensure_ascii=False)
            if isinstance(value, int):
                return str(value)
            if isinstance(value, Decimal):
                if not value.is_finite():
                    raise ValueError('Non-finite YAML Decimal')
                return str(value)
            if isinstance(value, float):
                if not math.isfinite(value):
                    raise ValueError('Non-finite YAML floating-point value')
                return repr(value)
            if callable(getattr(value, 'code', None)):
                return scalar(value.code())
            if isinstance(value, Enum):
                return scalar(value.value if isinstance(value.value, (str, int)) else value.name)
            raise TypeError(f'Unsupported YAML scalar: {type(value).__name__}')

        def sequence(values):
            return '[' + ', '.join(values) + ']'

        def mapping(pairs):
            return '{' + ', '.join(key + ': ' + value for key, value in pairs) + '}'

        def emit(source, preview=False):
            value, kind = self._node_kind(source)
            if kind is None:
                return scalar(value)
            ident = id(value)
            if not preview and ident in assigned:
                return '*' + assigned[ident]
            if ident in rendering:
                if preview:
                    return '*cycle'
                raise ValueError('Cycle without a YAML anchor')
            marker = None
            if not preview and ident in references:
                marker = 'id' + str(len(assigned) + 1)
                assigned[ident] = marker
            rendering.add(ident)
            try:
                pairs = children(value, kind)
                if kind == 'sdo':
                    fields = mapping([(scalar(name), emit(child, preview)) for name, child in pairs])
                    output = (mapping([(scalar('$kind'), scalar('sdo')),
                                       (scalar('$type'), scalar(type(value).__qualname__)),
                                       (scalar('$fields'), fields)]) if diagnostic else fields)
                elif kind == 'map':
                    if diagnostic:
                        entries = sequence([sequence([emit(key, preview), emit(child, preview)])
                                            for key, child in pairs])
                        output = mapping([(scalar('$kind'), scalar('map')),
                                          (scalar('$entries'), entries)])
                    else:
                        if any(not isinstance(key, str) for key, _ in pairs):
                            raise TypeError('Non-string YAML map key requires diagnostic profile')
                        output = mapping([(scalar(key), emit(child, preview)) for key, child in pairs])
                else:
                    items = sequence([emit(child, preview) for _, child in pairs])
                    output = (mapping([(scalar('$kind'), scalar(kind)), (scalar('$items'), items)])
                              if diagnostic else items)
            finally:
                rendering.remove(ident)
            return ('&' + marker + ' ' if marker is not None else '') + output

        if aReferenceMode is Ref.OPTIMIZED_TEXT_OUTPUT_SIZE:
            # Assess each shared noncyclic node using its actual rendered text
            # length, not an arbitrary incoming-edge threshold. Nested choices
            # and cross-edge effects remain local estimates, not global optima.
            def find_nodes(source, found):
                value, kind = self._node_kind(source)
                if kind is None or id(value) in found:
                    return
                found[id(value)] = value
                for key, child in children(value, kind):
                    if kind == 'map':
                        find_nodes(key, found)
                    find_nodes(child, found)
            nodes = {}
            find_nodes(aObject, nodes)
            for ident, count in counts.items():
                if ident in cycles or count <= 1:
                    continue
                estimated = len(emit(nodes[ident], preview=True))
                name = 'id' + str(len(references) + 1)
                overhead = len('&' + name + ' ') + (count - 1) * len('*' + name)
                if (count - 1) * estimated > overhead:
                    references.add(ident)

        return emit(aObject) + '\n'
