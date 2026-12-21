"""CPDiscovery factory for the built-in JSON format binding."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider import AIiSmartDataObjectFormatBindingProvider
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
from .aic_json_format_binding_provider import AIcJsonFormatBindingProvider

@category_provider_factory(provider_id='algites-json', categories=('JSON',))
class AIcJsonFormatBindingProviderFactory(AIiSmartDataObjectFormatBindingProviderFactory):
    """Reuse one stateless provider, checking the requested format category."""

    def __init__(self):
        self._provider = AIcJsonFormatBindingProvider()

    def get_implementation_interface_type(self) -> type[AIiSmartDataObjectFormatBindingProvider]:
        return AIiSmartDataObjectFormatBindingProvider

    def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
        return AIiCategoryProviderResolutionContext

    def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiSmartDataObjectFormatBindingProvider:
        if category != self._provider.getFormatId():
            raise ValueError(f'Unsupported JSON format category: {category!r}')
        if context is not None:
            raise ValueError('JSON format binding does not accept creation context')
        return self._provider
