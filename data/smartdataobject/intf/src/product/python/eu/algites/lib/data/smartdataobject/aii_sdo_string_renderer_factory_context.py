"""Marker for renderer resolution; the category alone identifies the profile."""
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext

class AIiSdoStringRendererFactoryContext(AIiCategoryProviderResolutionContext, abstract=True):
    """No duplicate profile descriptor is passed through the factory context."""
