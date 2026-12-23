import pytest
from eu.algites.lib.naming.convention.profile.standardprefix.aic_standard_prefix_name_convention_catalog_provider_factory import AIcStandardPrefixNameConventionCatalogProviderFactory
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.naming.convention.aii_name_convention_catalog_provider_factory import AIiNameConventionCatalogProviderFactory


@pytest.mark.parametrize('category', ['java', 'python', 'xmldefs', 'jsondefs', 'yamldefs'])
def test_discovered_catalog(category):
    registry = AIcCategoryProviderRegistry()
    registry.register_factories('profile', (AIcStandardPrefixNameConventionCatalogProviderFactory(),))
    catalog = registry.get_instance(AIiNameConventionCatalogProviderFactory, category, None, 'standardprefix')
    assert catalog is registry.get_instance(AIiNameConventionCatalogProviderFactory, category, None, 'standardprefix')
    assert catalog.convert_variable_value_between_conventions('CustomerAddress', 'upper_camel_case_1', 'all_lower_1') == 'customeraddress'
