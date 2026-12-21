"""Dedicated CPDiscovery resolver factory interface."""
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_rendering_output_purpose_resolver import AIiRenderingOutputPurposeResolver
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory

class AIiRenderingOutputPurposeResolverFactory(AIiCategoryProviderFactory[AIiRenderingOutputPurposeResolver, AIiCategoryProviderResolutionContext], abstract=True):
    """Typed resolver provider factory selected by annotation metadata."""
