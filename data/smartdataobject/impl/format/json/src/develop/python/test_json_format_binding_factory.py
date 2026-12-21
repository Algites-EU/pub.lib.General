"""CPDiscovery format binding identity and validation for JSON."""
import pytest
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
from eu.algites.lib.data.smartdataobject.impl.format.json.aic_json_format_binding_provider_factory import AIcJsonFormatBindingProviderFactory


class _UnexpectedResolutionContext(AIiCategoryProviderResolutionContext):
    """Concrete context rejected by a context-free factory."""


def test_single_instance_and_exact_category():
    """The specialized factory caches one provider and refuses bad categories/context."""
    factory = AIcJsonFormatBindingProviderFactory()
    first = factory.create_instance('JSON', None)
    assert first is factory.create_instance('JSON', None)
    assert first.getProviderId() == 'algites-json'
    assert first.getFormatId() == 'JSON'
    with pytest.raises(ValueError):
        factory.create_instance(None, None)
    with pytest.raises(ValueError):
        factory.create_instance('JSON-WRONG', None)
    with pytest.raises(ValueError):
        factory.create_instance('JSON', _UnexpectedResolutionContext())


def test_registry_factory_selection_and_introspection():
    """CPDiscovery advertises a binding category separately from renderer profiles."""
    factory = AIcJsonFormatBindingProviderFactory()
    catalog = AIcCategoryProviderRegistry()
    catalog.register_factories('format-provider', (factory,))
    assert catalog.get_available_categories(AIiSmartDataObjectFormatBindingProviderFactory) == {'JSON'}
    assert catalog.get_available_provider_ids(AIiSmartDataObjectFormatBindingProviderFactory, 'JSON') == {'algites-json'}
    first = catalog.get_instance(AIiSmartDataObjectFormatBindingProviderFactory, 'JSON', None)
    assert first is factory.create_instance('JSON', None)
    assert first is catalog.get_instance(AIiSmartDataObjectFormatBindingProviderFactory, 'JSON', None, 'algites-json')
