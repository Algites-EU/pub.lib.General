import pytest
from eu.algites.lib.naming.convention.profile.standardpostfix.aic_standard_postfix_name_convention_catalog_provider_factory import AIcStandardPostfixNameConventionCatalogProviderFactory
from eu.algites.lib.factory.cpdiscovery.impl.standard.aic_category_provider_registry import AIcCategoryProviderRegistry
from eu.algites.lib.naming.convention.aii_name_convention_catalog_provider_factory import AIiNameConventionCatalogProviderFactory


@pytest.mark.parametrize('category', ['java', 'python', 'xmldefs', 'jsondefs', 'yamldefs'])
def test_discovered_catalog(category):
    registry = AIcCategoryProviderRegistry()
    registry.register_factories('profile', (AIcStandardPostfixNameConventionCatalogProviderFactory(),))
    catalog = registry.get_instance(AIiNameConventionCatalogProviderFactory, category, None, 'standardpostfix')
    assert catalog is registry.get_instance(AIiNameConventionCatalogProviderFactory, category, None, 'standardpostfix')
    assert catalog.convert_variable_value_between_conventions('CustomerAddress', 'upper_camel_case_1', 'all_lower_1') == 'customeraddress'
