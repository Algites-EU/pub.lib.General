"""JSON-profile renderer of SDO graphs, separate from wire marshalling.

Reference identities are local to each rendering operation. The diagnostic
representation is self-describing and wraps field containers to avoid clashing
with user-defined semantic field names (including ``$id`` and ``$ref``).
"""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri

import json
import math
from collections.abc import Mapping, Sequence, Set
from decimal import Decimal
from enum import Enum

from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref


class AIcJsonSdoStringRenderer(AIiSdoStringRenderer):
    """Serialize a requested JSON profile without altering SDO field presence."""

    def getTextFormatProfile(self):
        """Return the immutable descriptor selected by the factory category."""
        return self._profile

    def __init__(self, aProfile):
        """Capture the complete text profile, not just its syntax identifier."""
        if aProfile is None or aProfile.getFormatTypeCode().upper() != 'JSON':
            raise ValueError('JSON SDO renderer requires a JSON profile')
        self._profile = aProfile

    @staticmethod
    def _node_kind(value):
        """Return the graph-node kind, without using structural equality/hash."""
        from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
        from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
        if isinstance(value, AIcSmartDataObjectProxy):
            value = value._proxied_object
        if isinstance(value, AIcSmartDataObject):
            return value, 'sdo'
        if isinstance(value, Mapping):
            return value, 'map'
        if isinstance(value, Set) and not isinstance(value, (str, bytes, frozenset)):
            return value, 'set'
        if isinstance(value, (list, tuple)) or (
                isinstance(value, Sequence) and not isinstance(value, (str, bytes, bytearray))):
            return value, 'list'
        return value, None

    def render(self, aObject: 'AIiSmartDataObject', aValueMode: 'AInSdoFieldValueLoadingMode', aReferenceMode: 'AInTextOutputObjectReferenceMode') -> str:
        """Return valid JSON; fail explicitly for unsupported modes and cycles."""
        if aObject is None or aValueMode is None or aReferenceMode is None:
            raise TypeError('Object, value mode and reference mode are required')
        if aValueMode not in (AInSdoFieldValueLoadingMode.RAW_VALUES,
                             AInSdoFieldValueLoadingMode.EFFECTIVE_VALUES):
            raise ValueError(f'Unknown value mode: {aValueMode}')
        if (hasattr(self._profile, 'isReferenceModeSupported') and
                not self._profile.isReferenceModeSupported(aReferenceMode)):
            raise ValueError(f'Profile {self._profile.getId()} does not support {aReferenceMode}')
        diagnostic = bool(getattr(self._profile, 'isDiagnostic', lambda: False)())
        encoding = getattr(self._profile, 'getReferenceEncoding', lambda: None)()
        encoding_name = getattr(encoding, 'value', str(encoding))
        dotnet = encoding_name == 'JSON_DOTNET'
        if aReferenceMode is not Ref.NO_REFERENCES and not (dotnet or diagnostic):
            raise ValueError('Selected JSON profile has no reference encoding')

        field_cache = {}

        def children(value, kind):
            if kind == 'sdo':
                identity = id(value)
                if identity not in field_cache:
                    field_cache[identity] = [(name, virtual.getValueRepresentation())
                                             for name, virtual in value._toMapping(aValueMode, False).items()]
                return field_cache[identity]
            if kind == 'map':
                return list(value.items())
            if kind == 'set':
                return [(None, item) for item in sorted(value, key=repr)]
            return [(None, item) for item in value]

        counts, seen, active, cycle_targets, nodes = {}, set(), set(), set(), {}

        def scan(value):
            value, kind = self._node_kind(value)
            if kind is None:
                return
            ident = id(value)
            nodes[ident] = value
            counts[ident] = counts.get(ident, 0) + 1
            if ident in active:
                cycle_targets.add(ident)
                return
            if ident in seen:
                return
            seen.add(ident)
            active.add(ident)
            for key, item in children(value, kind):
                if kind == 'map':
                    scan(key)
                scan(item)
            active.remove(ident)

        scan(aObject)
        if aReferenceMode is Ref.NO_REFERENCES and cycle_targets:
            raise ValueError('NO_REFERENCES cannot represent a cyclic SDO graph')
        if aReferenceMode is Ref.ALL_OBJECTS:
            referenced = set(counts)
        elif aReferenceMode is Ref.REPEATED_OBJECTS:
            referenced = {ident for ident, count in counts.items() if count > 1}
        elif aReferenceMode is Ref.CYCLIC_REFERENCES_ONLY:
            referenced = cycle_targets
        elif aReferenceMode is Ref.OPTIMIZED_TEXT_OUTPUT_SIZE:
            # Mandatory reference targets break cycles. Noncyclic sharing is
            # selected later by comparing the actual emitted JSON text costs.
            referenced = set(cycle_targets)
        else:
            referenced = set()
        assigned, in_progress = {}, set()

        def convert(value):
            value, kind = self._node_kind(value)
            if kind is None:
                if isinstance(value, AIcUri):
                    return str(value)
                if value is None or isinstance(value, (str, bool, int)):
                    return value
                if isinstance(value, float):
                    if not math.isfinite(value):
                        raise ValueError('Non-finite JSON floating-point value')
                    return value
                if isinstance(value, Decimal):
                    if not value.is_finite():
                        raise ValueError('Non-finite Decimal is not JSON-compatible')
                    return value
                if hasattr(value, 'code') and callable(value.code):
                    return convert(value.code())
                if isinstance(value, Enum):
                    return value.value if isinstance(value.value, (str, int)) else value.name
                raise TypeError(f'Unsupported SDO JSON scalar: {type(value).__name__}')

            ident = id(value)
            if ident in assigned:
                return {'$ref': assigned[ident]}
            if ident in in_progress:
                raise ValueError('Graph contains a cycle without an assigned reference identity')
            marker = None
            if ident in referenced:
                marker = str(len(assigned) + 1)
                assigned[ident] = marker
            in_progress.add(ident)
            try:
                if kind == 'sdo':
                    fields = {key: convert(child) for key, child in children(value, kind)}
                    if diagnostic:
                        node = {'$kind': 'sdo', '$type': type(value).__qualname__, '$fields': fields}
                    else:
                        node = fields
                elif kind == 'map':
                    items = children(value, kind)
                    if diagnostic:
                        node = {'$kind': 'map', '$entries': [[convert(key), convert(child)]
                                                           for key, child in items]}
                    else:
                        if any(not isinstance(key, str) for key, _ in items):
                            raise TypeError('Non-string JSON map key is unsupported outside diagnostics')
                        node = {key: convert(child) for key, child in items}
                else:
                    items = [convert(child) for _, child in children(value, kind)]
                    node = {'$kind': kind, '$items': items} if diagnostic else items
                if marker is not None:
                    if isinstance(node, list):
                        node = {'$id': marker, '$values': node}
                    else:
                        if not diagnostic and any(k in node for k in ('$id', '$ref')):
                            raise ValueError('Reserved $id/$ref field collides with reference encoding')
                        node = {'$id': marker, **node}
                return node
            finally:
                in_progress.remove(ident)

        def emit(node, depth=0):
            """Write exact Decimal lexemes, without float precision loss."""
            if isinstance(node, Decimal):
                return str(node)
            if isinstance(node, dict):
                entries = [json.dumps(key, ensure_ascii=False) + ':' +
                           (' ' if diagnostic else '') + emit(val, depth + 1)
                           for key, val in node.items()]
                if not diagnostic or not entries:
                    return '{' + ','.join(entries) + '}'
                indent = '  ' * (depth + 1)
                return '{\n' + indent + (',\n' + indent).join(entries) + '\n' + '  ' * depth + '}'
            if isinstance(node, list):
                entries = [emit(value, depth + 1) for value in node]
                if not diagnostic or not entries:
                    return '[' + ','.join(entries) + ']'
                indent = '  ' * (depth + 1)
                return '[\n' + indent + (',\n' + indent).join(entries) + '\n' + '  ' * depth + ']'
            return json.dumps(node, ensure_ascii=False, allow_nan=False)

        if aReferenceMode is Ref.OPTIMIZED_TEXT_OUTPUT_SIZE:
            # Each candidate compares one full inline representation with the
            # same node bearing an ID plus the aliases needed by other inbound
            # edges. The heuristic uses real serializer lengths rather than an
            # incoming-edge threshold. Choices are local: shared descendants
            # mean global minimality is not guaranteed.
            for ident, incoming in counts.items():
                if incoming <= 1 or ident in cycle_targets:
                    continue
                node = nodes[ident]
                assigned.clear()
                without = len(emit(convert(node)))
                assigned.clear()
                referenced.add(ident)
                with_id = len(emit(convert(node)))
                referenced.remove(ident)
                assigned.clear()
                ref_length = len(emit({'$ref': '1'}))
                if (incoming - 1) * without > (with_id - without) + (incoming - 1) * ref_length:
                    referenced.add(ident)
            assigned.clear()

        return emit(convert(aObject))
