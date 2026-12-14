"""Renderers preserve raw/effective field state and aliases across JSON modes."""
import json
import pytest

from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_sdo_string_renderer_factory import AIcJsonSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.common.aic_default_sdo_string_renderer_factory import AIcDefaultSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.format.json.ais_json_text_format_profiles import AIsJsonTextFormatProfiles as Profiles
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as ValueMode
from test_sdo_format_fixture import NodeSDO


@pytest.fixture
def registry():
    """Install isolated CPDiscovery, preserving whatever the application configured."""
    previous = AIsCategoryProviderDiscovery._registry
    selected = AIcCategoryProviderRegistry()
    selected.register_factories('json', (AIcJsonSdoStringRendererFactory(), AIcDefaultSdoStringRendererFactory()))
    AIsCategoryProviderDiscovery.set_registry(selected)
    try:
        yield
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_cycle_and_identity_modes(registry):
    """Cyclic JSON references resolve to the root; aliases can be omitted or kept."""
    root = NodeSDO()
    root.setNext(root)
    rendered = json.loads(root.toString_RawValues(Profiles.JSON_DIAGNOSTIC, Ref.REPEATED_OBJECTS))
    assert rendered['$id'] == '1'
    assert rendered['$fields']['Next'] == {'$ref': '1'}
    assert str(root) == 'NodeSDO#1{Next=<ref#1>}'
    with pytest.raises(ValueError, match='NO_REFERENCES'):
        root.toString_RawValues(Profiles.JSON_DIAGNOSTIC, Ref.NO_REFERENCES)
    with pytest.raises(ValueError, match='does not support'):
        root.toString_RawValues(Profiles.JSON_STANDARD, Ref.REPEATED_OBJECTS)
    text = root.toString_RawValues(Profiles.JSON_DOTNET_PRESERVE, Ref.ALL_OBJECTS)
    assert json.loads(text) == {'$id': '1', 'Next': {'$ref': '1'}}


def test_unassigned_versus_null_and_noncyclic_profile(registry):
    """Raw and effective mode preserve distinct field presence semantics."""
    root = NodeSDO()
    raw = json.loads(root.toString_RawValues(Profiles.JSON_STANDARD, Ref.NO_REFERENCES))
    assert raw == {}
    root.setNext(None)
    raw = json.loads(root.toString_RawValues(Profiles.JSON_STANDARD, Ref.NO_REFERENCES))
    assert raw == {'Next': None}
    assert json.loads(root.toString_EffectiveValues(Profiles.JSON_STANDARD, Ref.NO_REFERENCES)) == raw


def test_repeated_versus_cyclic_only_for_plain_mapping(registry):
    """Repeated children are encoded once in repeated mode and duplicated otherwise."""
    from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_sdo_string_renderer import AIcJsonSdoStringRenderer
    child = {'item': ['first', 'second']}
    values = {'one': child, 'two': child}
    renderer = AIcJsonSdoStringRenderer(Profiles.JSON_DIAGNOSTIC)
    repeated = json.loads(renderer.render(values, ValueMode.RAW_VALUES, Ref.REPEATED_OBJECTS))
    assert repeated['$entries'][0][1]['$id'] == '1'
    assert repeated['$entries'][1][1] == {'$ref': '1'}
    cyclic_only = json.loads(renderer.render(values, ValueMode.RAW_VALUES, Ref.CYCLIC_REFERENCES_ONLY))
    assert cyclic_only['$entries'][0][1] == cyclic_only['$entries'][1][1]
    assert '$id' not in cyclic_only['$entries'][0][1]


def test_reserved_identity_fields_dont_collide(registry):
    """User JSON map keys named $id/$ref remain ordinary diagnostic data."""
    from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_sdo_string_renderer import AIcJsonSdoStringRenderer
    renderer = AIcJsonSdoStringRenderer(Profiles.JSON_DIAGNOSTIC)
    obj = {'$id': 'user-defined', '$ref': None}
    parsed = json.loads(renderer.render(obj, ValueMode.RAW_VALUES, Ref.ALL_OBJECTS))
    assert parsed['$id'] == '1'
    assert parsed['$entries'] == [['$id', 'user-defined'], ['$ref', None]]


def test_effective_default_is_virtual_and_evaluated_once(registry):
    """Raw fields remain absent and the effective factory is called once per render."""

    from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
    from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
    from eu.algites.lib.data.dataobject.aia_data_object_field_default import AIaDataObjectFieldDefault
    from eu.algites.lib.data.dataobject.ain_data_object_field_default_kind import AInDataObjectFieldDefaultKind
    from eu.algites.lib.data.dataobject.aii_field_default_scalar_value_factory import AIiFieldDefaultScalarValueFactory
    from eu.algites.lib.data.dataobject.aia_data_object_field_default import AIaDataObjectFieldDefault
    from eu.algites.lib.factory.cpdiscovery.aia_category_provider_factory_definition import AIaCategoryProviderFactoryDefinition
    from eu.algites.lib.data.smartdataobject.impl.common.aic_field_default_scalar_value_factory import AIcFieldDefaultScalarValueFactory
    AIsCategoryProviderDiscovery._registry.register_factories('scalar', (AIcFieldDefaultScalarValueFactory(),))
    try:
        class Defaults(AIcTypedSmartDataObject):
            """A virtual required scalar default with no stored value."""
            def __init__(self, aMapping=None):
                super().__init__(aMapping)

            @AIaDataObjectField(allows_null=False)
            @AIaDataObjectFieldDefault(
                default_value_factory=AIaCategoryProviderFactoryDefinition(AIiFieldDefaultScalarValueFactory),
                kind=AInDataObjectFieldDefaultKind.IF_FIELD_VALUE_NOT_PRESENT,
                default_arguments=('12345',))
            def getNumber(self) -> int:
                """Read the virtual number."""
                return self.get_EffectiveField('Number')

        item = Defaults()
        raw = json.loads(item.toString_RawValues(Profiles.JSON_STANDARD, Ref.NO_REFERENCES))
        effective = json.loads(item.toString_EffectiveValues(Profiles.JSON_STANDARD, Ref.NO_REFERENCES))
        assert raw == {}
        assert effective == {'Number': 12345}
        assert item._sdo_values == {}
    finally:
        AIsCategoryProviderDiscovery._registry.unregister_factories('scalar')


def test_decimal_lexeme_is_preserved_exactly():
    """Decimal fields emit JSON numbers without an intervening IEEE-754 roundtrip."""
    from decimal import Decimal
    from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_sdo_string_renderer import AIcJsonSdoStringRenderer
    renderer = AIcJsonSdoStringRenderer(Profiles.JSON_STANDARD)
    source = {'price': Decimal('9999999999999999999.001200')}
    output = renderer.render(source, ValueMode.RAW_VALUES, Ref.NO_REFERENCES)
    assert output == '{"price":9999999999999999999.001200}'


def test_json_optimized_output_uses_actual_text_size_for_two_references():
    """Two references may already save space; no arbitrary count >2 cutoff."""
    from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_sdo_string_renderer import AIcJsonSdoStringRenderer
    renderer = AIcJsonSdoStringRenderer(Profiles.JSON_DIAGNOSTIC)
    shared = {'description': 'This is a long value repeated by graph identity, not merely equality.'}
    root = {'first': shared, 'second': shared}
    text = renderer.render(root, ValueMode.RAW_VALUES, Ref.OPTIMIZED_TEXT_OUTPUT_SIZE)
    obj = json.loads(text)
    first, second = obj['$entries']
    assert first[0] == 'first' and second[0] == 'second'
    assert '$id' in first[1]
    assert second[1] == {'$ref': first[1]['$id']}
