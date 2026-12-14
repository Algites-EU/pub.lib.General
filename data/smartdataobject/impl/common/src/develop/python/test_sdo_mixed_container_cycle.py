"""Graph identity and default renderer regressions through mixed containers."""
from __future__ import annotations

from collections.abc import Set

import pytest

from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as Values
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Refs
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_default_sdo_string_renderer import AIcDefaultSdoStringRenderer


class IdentitySet(Set):
    """Set whose members are matched by identity, allowing cyclic unhashable lists."""

    def __init__(self):
        """Initialize the ordered identity store."""
        self.items = []

    def __contains__(self, item):
        """Use identity rather than potentially recursive member hashing."""
        return any(child is item for child in self.items)

    def __iter__(self):
        """Yield stored members in insertion order."""
        return iter(self.items)

    def __len__(self):
        """Return current membership count."""
        return len(self.items)

    def add(self, value):
        """Insert an identity-unique member."""
        if value not in self:
            self.items.append(value)


class PayloadNode(AIiDataObject):
    """Unconstrained payload field for a recursive graph fixture."""

    @AIaDataObjectField(dataFieldName='payload')
    def getPayload(self) -> object:
        """Read the current payload."""
        ...


@AIaSmartDataObjectImplementationBinding(readContracts=(PayloadNode,))
class PayloadSdo(AIcTypedSmartDataObject, PayloadNode):
    """Writable node with existing SDO graph semantics."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)


    def getPayload(self) -> object:
        """Read the effective value of the payload field."""
        return self.get_EffectiveField('Payload')

    def setPayload(self, value: object):
        """Store the payload without creating virtual defaults."""
        self.set_RawField('Payload', value)


def graph(self_reference: bool = True) -> PayloadSdo:
    """Construct SDO → identity Set → List → Map → SDO."""
    root = PayloadSdo()
    member_set = IdentitySet()
    member_set.add([{'back': root if self_reference else PayloadSdo()}])
    root.setPayload(member_set)
    return root


def test_equality_hash_and_aliasing_survive_mixed_container_cycles():
    """Equivalent mixed cycles have identical hashes but different topology does not."""
    first, second = graph(), graph()
    assert first == second
    assert hash(first) == hash(second)
    assert first != graph(False)


def test_default_renderer_uses_one_traversal_for_all_graph_nodes():
    """The default output must terminate without recursively invoking container repr."""
    renderer = AIcDefaultSdoStringRenderer()
    root = graph()
    text = renderer.render(root, Values.RAW_VALUES, Refs.REPEATED_OBJECTS)
    assert text.startswith('PayloadSdo#1{Payload=Set{')
    assert 'List[Map{"back"=<ref#1>}]' in text
    assert 'Set#' in renderer.render(root, Values.RAW_VALUES, Refs.ALL_OBJECTS)
    assert '<ref#1>' in renderer.render(root, Values.RAW_VALUES, Refs.CYCLIC_REFERENCES_ONLY)
    with pytest.raises(ValueError, match='NO_REFERENCES'):
        renderer.render(root, Values.RAW_VALUES, Refs.NO_REFERENCES)


def test_default_renderer_omits_missing_raw_fields():
    """Absent fields must not be materialized by diagnostics."""
    assert AIcDefaultSdoStringRenderer().render(
        PayloadSdo(), Values.RAW_VALUES, Refs.NO_REFERENCES) == 'PayloadSdo{}'


def test_normal_to_string_uses_raw_default_with_cpdiscovery():
    """The public default string entry point must use the common factory."""
    from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
    from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
    from eu.algites.lib.data.smartdataobject.impl.common.aic_default_sdo_string_renderer_factory import AIcDefaultSdoStringRendererFactory
    before = AIsCategoryProviderDiscovery._registry
    registry = AIcCategoryProviderRegistry()
    try:
        registry.register_factories('builtins', (AIcDefaultSdoStringRendererFactory(),))
        AIsCategoryProviderDiscovery.set_registry(registry)
        assert str(graph()).startswith('PayloadSdo#1{Payload=Set{')
    finally:
        AIsCategoryProviderDiscovery.set_registry(before)


def test_nested_non_sdo_sequence_cycle_and_reused_acyclic_container():
    """Tuple/set/list/map paths and repeated aliases have distinct reference modes."""
    root = PayloadSdo()
    set_value = IdentitySet()
    set_value.add([{'back': root}])
    root.setPayload((set_value,))
    renderer = AIcDefaultSdoStringRenderer()
    text = renderer.render(root, Values.RAW_VALUES, Refs.REPEATED_OBJECTS)
    assert text.startswith('PayloadSdo#1{Payload=List[Set{List[Map{')
    assert '"back"=<ref#1>' in text
    assert root == root
    assert isinstance(hash(root), int)

    repeated = PayloadSdo()
    shared = {'title': 'same instance'}
    repeated.setPayload([shared, shared])
    repeated_text = renderer.render(repeated, Values.RAW_VALUES, Refs.REPEATED_OBJECTS)
    assert 'Map#1' in repeated_text
    assert '<ref#1>' in repeated_text
    raw_text = renderer.render(repeated, Values.RAW_VALUES, Refs.NO_REFERENCES)
    assert raw_text.count('Map{') == 2
    assert '<ref#' not in raw_text


def test_non_sdo_container_self_cycle_is_safe_for_all_graph_operations():
    """A cycle entirely inside a list must not require an SDO back-edge."""
    def make_root():
        root = PayloadSdo()
        values = []
        values.append(values)
        root.setPayload(values)
        return root

    first, second = make_root(), make_root()
    assert first == second
    assert hash(first) == hash(second)
    renderer = AIcDefaultSdoStringRenderer()
    text = renderer.render(first, Values.RAW_VALUES, Refs.REPEATED_OBJECTS)
    assert text == 'PayloadSdo{Payload=List#1[<ref#1>]}'
    with pytest.raises(ValueError, match='NO_REFERENCES'):
        renderer.render(first, Values.RAW_VALUES, Refs.NO_REFERENCES)
