"""Diagnostic XML identity graph tests and XML-safety regressions."""
from xml.etree import ElementTree as ET
import pytest
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_sdo_string_renderer import AIcXmlSdoStringRenderer
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_sdo_string_renderer_factory import AIcXmlSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.format.xml.ais_xml_text_format_profiles import AIsXmlTextFormatProfiles as Profiles
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as Ref
from eu.algites.lib.data.smartdataobject.ain_sdo_field_value_loading_mode import AInSdoFieldValueLoadingMode as VM
from test_sdo_format_fixture import NodeSDO

_NS = '{https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/data/smartdataobject/diagnostics_1.xsd}'


@pytest.fixture
def registry():
    previous = AIsCategoryProviderDiscovery._registry
    new = AIcCategoryProviderRegistry()
    new.register_factories('xml-diag', (AIcXmlSdoStringRendererFactory(),))
    AIsCategoryProviderDiscovery.set_registry(new)
    try:
        yield
    finally:
        AIsCategoryProviderDiscovery.set_registry(previous)


def test_xml_cycle_identity_and_profile_resolution(registry):
    root = NodeSDO()
    root.setNext(root)
    result = ET.fromstring(root.toString_RawValues(Profiles.XML_DIAGNOSTIC, Ref.REPEATED_OBJECTS))
    assert result.tag == _NS + 'graph'
    object_node = result.find(_NS + 'object')
    assert object_node.get('id') == 'id1'
    assert object_node.find(_NS + 'field/' + _NS + 'ref').get('target') == 'id1'
    with pytest.raises(ValueError, match='NO_REFERENCES'):
        root.toString_RawValues(Profiles.XML_DIAGNOSTIC, Ref.NO_REFERENCES)


def test_xml_raw_vs_effective_and_typed_scalars(registry):
    root = NodeSDO()
    assert ET.fromstring(root.toString_RawValues(Profiles.XML_DIAGNOSTIC, Ref.NO_REFERENCES)).find(
        _NS + 'object/' + _NS + 'field') is None
    root.setNext(None)
    result = ET.fromstring(root.toString_EffectiveValues(Profiles.XML_DIAGNOSTIC, Ref.NO_REFERENCES))
    assert result.find(_NS + 'object/' + _NS + 'field/' + _NS + 'value').attrib == {'type': 'null'}


def test_xml_maps_shared_identity_and_invalid_characters():
    renderer = AIcXmlSdoStringRenderer(Profiles.XML_DIAGNOSTIC)
    child = ['a', 'b']
    source = {'first': child, 'second': child}
    result = ET.fromstring(renderer.render(source, VM.RAW_VALUES, Ref.ALL_OBJECTS))
    assert result.find('.//' + _NS + 'ref') is not None
    assert result.find('.//' + _NS + 'ref').get('target')
    assert '&amp;' in renderer.render({'text': '<&>'}, VM.RAW_VALUES, Ref.NO_REFERENCES)
    with pytest.raises(ValueError, match='invalid XML'):
        renderer.render({'bad': '\x00'}, VM.RAW_VALUES, Ref.NO_REFERENCES)


def test_xml_optimized_short_vs_repeated():
    renderer = AIcXmlSdoStringRenderer(Profiles.XML_DIAGNOSTIC)
    item = ['a very long string so reusing the node is cheaper than duplicating it']
    source = {'x': item, 'y': item}
    result = ET.fromstring(renderer.render(source, VM.RAW_VALUES, Ref.OPTIMIZED_TEXT_OUTPUT_SIZE))
    assert result.find('.//' + _NS + 'ref') is not None
