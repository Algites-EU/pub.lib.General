"""Verify provider identity and real installed wheel registration."""
from importlib.metadata import entry_points

import pytest
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.impl.common.aic_default_sdo_string_renderer_factory import AIcDefaultSdoStringRendererFactory


@pytest.mark.parametrize('factory,provider_id,categories,entry_name', [
    (AIcDefaultSdoStringRendererFactory, 'algites-sdo-default-output', ('algites-sdo-default-output_1',), 'algites_sdo_default_renderer'),
])
def test_installed_renderer_factory(factory, provider_id, categories, entry_name):
    entries = [entry for entry in entry_points(group='eu.algites.lib.factory.cpdiscovery.factories')
               if entry.name == entry_name]
    assert len(entries) == 1
    assert entries[0].load() is factory
    assert factory.__catprov_provider_id__ == provider_id
    assert set(factory.__catprov_categories__) == set(categories)


def test_common_distribution_has_only_format_independent_renderer_entry_point():
    entry, = [item for item in entry_points(group='eu.algites.lib.factory.cpdiscovery.factories')
              if item.name == 'algites_sdo_default_renderer']
    assert entry.dist is not None
    assert {item.name for item in entry.dist.entry_points
            if item.group == entry.group
            and issubclass(item.load(), AIiSdoStringRendererFactory)} == {'algites_sdo_default_renderer'}
