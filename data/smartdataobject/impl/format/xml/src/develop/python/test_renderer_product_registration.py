"""Verify provider identity and real installed wheel registration."""
from importlib.metadata import entry_points

import pytest
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_sdo_string_renderer_factory import AIcXmlSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.format.xml.aic_xml_xsd_sdo_string_renderer_factory import AIcXmlXsdSdoStringRendererFactory


@pytest.mark.parametrize('factory,provider_id,categories,entry_name', [
    (AIcXmlSdoStringRendererFactory, 'algites-xml-diagnostic', ('xml-diagnostic-1',), 'algites_xml_sdo_renderer'),
    (AIcXmlXsdSdoStringRendererFactory, 'algites-xml-xsd', ('xml-xsd-1',), 'algites_xml_xsd_sdo_renderer'),
])
def test_installed_renderer_factory(factory, provider_id, categories, entry_name):
    entries = [entry for entry in entry_points(group='eu.algites.lib.factory.cpdiscovery.factories')
               if entry.name == entry_name]
    assert len(entries) == 1
    assert entries[0].load() is factory
    assert factory.__catprov_provider_id__ == provider_id
    assert set(factory.__catprov_categories__) == set(categories)
