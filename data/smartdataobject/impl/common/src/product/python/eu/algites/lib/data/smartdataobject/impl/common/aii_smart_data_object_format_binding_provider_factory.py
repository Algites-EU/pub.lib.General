"""Specialized CPDiscovery factory for SDO format binding providers."""
from __future__ import annotations
from abc import ABC
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_smart_data_object_format_binding_provider import AIiSmartDataObjectFormatBindingProvider

class AIiSmartDataObjectFormatBindingProviderFactory(
        AIiCategoryProviderFactory[AIiSmartDataObjectFormatBindingProvider,
                                    AIiCategoryProviderResolutionContext], ABC, abstract=True):
    """Resolve a format-specific, reusable metadata/codec provider by category."""
