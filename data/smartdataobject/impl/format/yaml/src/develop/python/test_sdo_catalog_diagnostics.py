import pytest
import yaml
from importlib.metadata import entry_points
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_format_binding_provider import _Unmarshaller


def test_catalogued_yaml_syntax_error():
    locEntries = [locEntry for locEntry in entry_points(group='eu.algites.lib.factory.cpdiscovery.factories')
                  if locEntry.name == 'algites_sdo_diagnostic']
    assert len(locEntries) == 1
    locRegistry = AIcCategoryProviderRegistry()
    locRegistry.register_factories('sdo-diagnostic-test', (locEntries[0].load()(),))
    locPrevious = AIsCategoryProviderDiscovery._registry
    AIsCategoryProviderDiscovery.set_registry(locRegistry)
    try:
        with pytest.raises(yaml.YAMLError) as locError:
            _Unmarshaller._parse('Name: example\n- alpha\n')
        assert 'Invalid YAML document syntax at line 2, column 1' in str(locError.value)
        assert isinstance(locError.value.__cause__, yaml.MarkedYAMLError)
    finally:
        AIsCategoryProviderDiscovery.set_registry(locPrevious)
