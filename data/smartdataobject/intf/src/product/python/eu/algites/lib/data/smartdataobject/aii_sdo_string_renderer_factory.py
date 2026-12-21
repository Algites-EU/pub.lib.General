"""Dedicated CPDiscovery SPI for string rendering by profile category."""
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory
from .aii_sdo_string_renderer import AIiSdoStringRenderer
from .aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext

class AIiSdoStringRendererFactory(AIiCategoryProviderFactory[AIiSdoStringRenderer, AIiSdoStringRendererFactoryContext], abstract=True):
    """Each factory may support several profile IDs with explicit context."""
