"""CPDiscovery factory for diagnostic catalogs, independent of severity policy."""
from abc import ABC
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_diagnostic_catalog import AIiDiagnosticCatalog


class AIiDiagnosticCatalogProviderFactory(
        AIiCategoryProviderFactory[AIiDiagnosticCatalog, AIiCategoryProviderResolutionContext], ABC, abstract=True):
    """Resolve a diagnostic catalog by provider and category."""
