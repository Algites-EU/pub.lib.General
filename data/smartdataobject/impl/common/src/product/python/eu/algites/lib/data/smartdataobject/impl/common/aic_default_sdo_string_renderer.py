"""Format-independent, graph-aware SDO diagnostic text output.

Use the existing virtual raw/effective fields and render standard containers
without delegating to recursively implemented ``__str__`` or ``__repr__``.
This is an inspection format and is not intended to be parsed back into SDOs.
"""
from __future__ import annotations

from collections.abc import Mapping, Sequence, Set

from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
from .ais_sdo_string_rendering_defaults import AIsSdoStringRenderingDefaults


def _normalize(value):
    """Unwrap read-only projections for graph identity tracking."""
    from .aic_smart_data_object_proxy import AIcSmartDataObjectProxy
    return value._proxied_object if isinstance(value, AIcSmartDataObjectProxy) else value


def _kind(value):
    """Classify recursively traversable values before scalar formatting."""
    from .aic_smart_data_object import AIcSmartDataObject
    if isinstance(value, AIcSmartDataObject):
        return 'sdo'
    if isinstance(value, Mapping):
        return 'map'
    if isinstance(value, Set) and not isinstance(value, (str, bytes)):
        return 'set'
    if isinstance(value, Sequence) and not isinstance(value, (str, bytes, bytearray)):
        return 'list'
    return None


def _scalar(value):
    """Format a non-container leaf without calling SDO or container __str__."""
    if value is None:
        return 'null'
    if isinstance(value, str):
        return '"' + (value.replace('\\', '\\\\').replace('"', '\\"')
                   .replace('\n', '\\n').replace('\r', '\\r').replace('\t', '\\t')) + '"'
    if value is True:
        return 'true'
    if value is False:
        return 'false'
    return str(value)


class _State:
    """Keep snapshots and identity bookkeeping local to one render call."""

    def __init__(self, mode, references):
        """Initialize value-selection and reference policy."""
        self.mode = mode
        self.references = references
        self.field_cache = {}
        self.counts = {}
        self.nodes = {}
        self.scanned = set()
        self.active = set()
        self.cycles = set()
        self.reference_targets = set()
        self.assigned = {}
        self.writing = set()
        self.next_id = 1

    def fields(self, sdo):
        """Cache virtual fields so scanning and output see the same defaults."""
        ident = id(sdo)
        if ident not in self.field_cache:
            self.field_cache[ident] = [(name, virtual.getValueRepresentation())
                                       for name, virtual in sdo._toMapping(self.mode, False).items()]
        return self.field_cache[ident]

    def children(self, node, kind):
        """Yield direct edges without evaluating object-string representations."""
        if kind == 'sdo':
            return [child for _, child in self.fields(node)]
        if kind == 'map':
            return [item for pair in node.items() for item in pair]
        return list(node)

    def scan(self, value):
        """Count incoming identity edges and detect back-edges through containers."""
        node = _normalize(value)
        kind = _kind(node)
        if kind is None:
            return
        ident = id(node)
        self.nodes[ident] = node
        self.counts[ident] = self.counts.get(ident, 0) + 1
        if ident in self.active:
            self.cycles.add(ident)
            return
        if ident in self.scanned:
            return
        self.scanned.add(ident)
        self.active.add(ident)
        try:
            for child in self.children(node, kind):
                self.scan(child)
        finally:
            self.active.remove(ident)

    def select_references(self):
        """Select referenced nodes according to existing text-reference modes."""
        if self.references is Ref.NO_REFERENCES and self.cycles:
            raise ValueError('NO_REFERENCES cannot render a cyclic SDO graph')
        for ident, count in self.counts.items():
            if (self.references is Ref.ALL_OBJECTS or
                    self.references is Ref.REPEATED_OBJECTS and count > 1 or
                    self.references in (Ref.CYCLIC_REFERENCES_ONLY,
                                        Ref.OPTIMIZED_TEXT_OUTPUT_SIZE) and ident in self.cycles):
                self.reference_targets.add(ident)
        if self.references is Ref.OPTIMIZED_TEXT_OUTPUT_SIZE:
            for ident, count in self.counts.items():
                if count <= 1 or ident in self.cycles:
                    continue
                length_inline = len(self.write(self.nodes[ident]))
                self.reference_targets.add(ident)
                length_annotated = len(self.write(self.nodes[ident]))
                self.reference_targets.remove(ident)
                if ((count - 1) * length_inline > length_annotated - length_inline +
                        (count - 1) * len('<ref#1>')):
                    self.reference_targets.add(ident)

    def write(self, value):
        """Start a clean emission pass; returns formatted diagnostic text."""
        self.assigned.clear()
        self.writing.clear()
        self.next_id = 1
        return self.append(value)

    def append(self, value):
        """Encode an arbitrary value, preserving identity when selected."""
        node = _normalize(value)
        kind = _kind(node)
        if kind is None:
            return _scalar(node)
        ident = id(node)
        if ident in self.assigned:
            return f'<ref#{self.assigned[ident]}>'
        if ident in self.writing:
            raise ValueError('Graph contains a cycle without a reference identity')
        self.writing.add(ident)
        marker = ''
        if ident in self.reference_targets:
            number = self.next_id
            self.next_id += 1
            self.assigned[ident] = number
            marker = f'#{number}'
        try:
            if kind == 'sdo':
                rendered = ', '.join(f'{name}={self.append(child)}'
                                     for name, child in self.fields(node))
                return f'{type(node).__name__}{marker}' + '{' + rendered + '}'
            if kind == 'map':
                rendered = ', '.join(f'{self.append(key)}={self.append(child)}'
                                     for key, child in node.items())
                return f'Map{marker}' + '{' + rendered + '}'
            rendered = ', '.join(self.append(child) for child in node)
            return (f'Set{marker}' + '{' + rendered + '}' if kind == 'set'
                    else f'List{marker}[' + rendered + ']')
        finally:
            self.writing.remove(ident)


class AIcDefaultSdoStringRenderer(AIiSdoStringRenderer):
    """Always-available, format-independent SDO renderer with safe graph references."""

    def getTextFormatProfile(self):
        """Return the constant built-in diagnostic profile."""
        return AIsSdoStringRenderingDefaults.BUILTIN_DEFAULT_PROFILE

    def render(self, aObject: 'AIiSmartDataObject', aValueMode: 'AInSdoFieldValueLoadingMode', aReferenceMode: 'AInTextOutputObjectReferenceMode') -> str:
        """Render raw/effective SDO fields and cyclic container graphs safely."""
        if aObject is None or aValueMode is None or aReferenceMode is None:
            raise ValueError('Object and rendering modes are required')
        if aValueMode not in (AInSdoFieldValueLoadingMode.RAW_VALUES,
                             AInSdoFieldValueLoadingMode.EFFECTIVE_VALUES):
            raise ValueError(f'Unsupported value mode: {aValueMode}')
        if not self.getTextFormatProfile().isReferenceModeSupported(aReferenceMode):
            raise ValueError(f'Unsupported reference mode: {aReferenceMode}')
        state = _State(aValueMode, aReferenceMode)
        state.scan(aObject)
        state.select_references()
        return state.write(aObject)
