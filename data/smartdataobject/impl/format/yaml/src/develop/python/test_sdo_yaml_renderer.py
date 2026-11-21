"""Native YAML anchors/aliases and raw/effective mode tests."""
import yaml
import pytest

from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_sdo_string_renderer import AIcYamlSdoStringRenderer
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_sdo_string_renderer_factory import AIcYamlSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.format.yaml.ais_yaml_text_format_profiles import AIsYamlTextFormatProfiles as Profiles
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as ValueMode
from test_sdo_format_fixture import NodeSDO


@pytest.fixture
def registry():
    """Install a replaceable isolated registry using the real factory contract."""
    previous = AIsCategoryProviderDiscovery._registry
    selected = AIcCategoryProviderRegistry()
    selected.register_factories('yaml', (AIcYamlSdoStringRendererFactory(),))
    AIsCategoryProviderDiscovery.set_registry(selected)
    try:
        yield
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_yaml_native_cycle_alias_and_modes(registry):
    node = NodeSDO()
    node.setNext(node)
    output = node.toString_RawValues(Profiles.YAML_NATIVE_REFERENCES, Ref.REPEATED_OBJECTS)
    parsed = yaml.safe_load(output)
    assert parsed['Next'] is parsed
    assert '&id1' in output and '*id1' in output
    assert '$ref' not in output
    with pytest.raises(ValueError, match='NO_REFERENCES'):
        node.toString_RawValues(Profiles.YAML_NATIVE_REFERENCES, Ref.NO_REFERENCES)
    with pytest.raises(ValueError, match='does not support'):
        node.toString_RawValues(Profiles.YAML_STANDARD, Ref.REPEATED_OBJECTS)


def test_yaml_diagnostic_preserves_field_names_and_cycle(registry):
    node = NodeSDO()
    node.setNext(node)
    doc = yaml.safe_load(node.toString_RawValues(Profiles.YAML_DIAGNOSTIC, Ref.CYCLIC_REFERENCES_ONLY))
    assert doc['$kind'] == 'sdo'
    assert doc['$fields']['Next'] is doc
    renderer = AIcYamlSdoStringRenderer(Profiles.YAML_DIAGNOSTIC)
    doc = yaml.safe_load(renderer.render({'$id': 'source', '$ref': None}, ValueMode.RAW_VALUES, Ref.ALL_OBJECTS))
    assert doc['$entries'] == [['$id', 'source'], ['$ref', None]]


def test_yaml_shared_noncycle_preserve_or_duplicate_and_optimize():
    child = {'some-very-long-key': ['a', 'b', 'c']}
    graph = {'x': child, 'y': child}
    renderer = AIcYamlSdoStringRenderer(Profiles.YAML_NATIVE_REFERENCES)
    repeated = yaml.safe_load(renderer.render(graph, ValueMode.RAW_VALUES, Ref.REPEATED_OBJECTS))
    assert repeated['x'] is repeated['y']
    cycles = yaml.safe_load(renderer.render(graph, ValueMode.RAW_VALUES, Ref.CYCLIC_REFERENCES_ONLY))
    assert cycles['x'] == cycles['y'] and cycles['x'] is not cycles['y']
    optimized = yaml.safe_load(renderer.render(graph, ValueMode.RAW_VALUES, Ref.OPTIMIZED_TEXT_OUTPUT_SIZE))
    assert optimized['x'] is optimized['y']
    tiny = {'x': [], 'y': []}
    tiny['y'] = tiny['x']
    optimized_tiny = yaml.safe_load(renderer.render(tiny, ValueMode.RAW_VALUES, Ref.OPTIMIZED_TEXT_OUTPUT_SIZE))
    assert optimized_tiny['x'] is not optimized_tiny['y']


def test_yaml_raw_presence_and_decimal(registry):
    from decimal import Decimal
    node = NodeSDO()
    assert yaml.safe_load(node.toString_RawValues(Profiles.YAML_STANDARD, Ref.NO_REFERENCES)) == {}
    node.setNext(None)
    assert yaml.safe_load(node.toString_EffectiveValues(Profiles.YAML_STANDARD, Ref.NO_REFERENCES)) == {'Next': None}
    renderer = AIcYamlSdoStringRenderer(Profiles.YAML_STANDARD)
    text = renderer.render({'n': Decimal('100000000000.001000')}, ValueMode.RAW_VALUES, Ref.NO_REFERENCES)
    assert '100000000000.001000' in text
    assert yaml.safe_load(text)['n'] == pytest.approx(100000000000.001)
