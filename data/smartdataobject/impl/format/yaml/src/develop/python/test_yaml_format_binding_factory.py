"""CPDiscovery format binding identity and validation for YAML."""
import pytest
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.yaml.aic_yaml_format_binding_provider_factory import AIcYamlFormatBindingProviderFactory


class _UnexpectedResolutionContext(AIiCategoryProviderResolutionContext):
    """Concrete context rejected by a context-free factory."""


def test_single_instance_and_exact_category():
    """The specialized factory caches one provider and refuses bad categories/context."""
    factory = AIcYamlFormatBindingProviderFactory()
    first = factory.create_instance('YAML', None)
    assert first is factory.create_instance('YAML', None)
    assert first.getProviderId() == 'algites-yaml'
    assert first.getFormatId() == 'YAML'
    with pytest.raises(ValueError):
        factory.create_instance(None, None)
    with pytest.raises(ValueError):
        factory.create_instance('YAML-WRONG', None)
    with pytest.raises(ValueError):
        factory.create_instance('YAML', _UnexpectedResolutionContext())


def test_registry_factory_selection_and_introspection():
    """CPDiscovery advertises a binding category separately from renderer profiles."""
    factory = AIcYamlFormatBindingProviderFactory()
    catalog = AIcCategoryProviderRegistry()
    catalog.register_factories('format-provider', (factory,))
    assert catalog.get_available_categories(AIiSmartDataObjectFormatBindingProviderFactory) == {'YAML'}
    assert catalog.get_available_provider_ids(AIiSmartDataObjectFormatBindingProviderFactory, 'YAML') == {'algites-yaml'}
    first = catalog.get_instance(AIiSmartDataObjectFormatBindingProviderFactory, 'YAML', None)
    assert first is factory.create_instance('YAML', None)
    assert first is catalog.get_instance(AIiSmartDataObjectFormatBindingProviderFactory, 'YAML', None, 'algites-yaml')
