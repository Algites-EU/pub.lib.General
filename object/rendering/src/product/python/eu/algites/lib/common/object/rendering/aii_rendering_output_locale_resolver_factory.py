"""Dedicated CPDiscovery resolver factory interface."""
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_rendering_output_locale_resolver import AIiRenderingOutputLocaleResolver
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory

class AIiRenderingOutputLocaleResolverFactory(AIiCategoryProviderFactory[AIiRenderingOutputLocaleResolver, AIiCategoryProviderResolutionContext], abstract=True):
    """Typed resolver provider factory selected by annotation metadata."""
