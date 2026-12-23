"""Typed CPDiscovery factory for naming catalogs and specialized contexts."""
from abc import ABC
from typing import TypeVar
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_name_convention_catalog import AIiNameConventionCatalog

I = TypeVar('I', bound=AIiNameConventionCatalog)
C = TypeVar('C', bound=AIiCategoryProviderResolutionContext)


class AIiNameConventionCatalogProviderFactory(AIiCategoryProviderFactory[I, C], ABC, abstract=True):
    """Resolve a naming catalog by provider and category."""
