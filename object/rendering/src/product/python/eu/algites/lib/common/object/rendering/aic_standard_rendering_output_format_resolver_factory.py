"""Standard service provider for the RenderingOutputFormatResolver factory SPI."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_rendering_output_format_resolver import AIiRenderingOutputFormatResolver
from .aii_rendering_output_format_resolver_factory import AIiRenderingOutputFormatResolverFactory
from .aii_rendering_output_format import AIiRenderingOutputFormat
from .ais_rendering_output_utils import AIsRenderingOutputUtils


@category_provider_factory(provider_id='algites-standard', categories=('default',))
class AIcStandardRenderingOutputFormatResolverFactory(AIiRenderingOutputFormatResolverFactory):
    """Stateless standard factory; pluggable through CategoryProviderDiscovery."""
    def get_implementation_interface_type(self) -> type[AIiRenderingOutputFormatResolver]:
        return AIiRenderingOutputFormatResolver

    def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
        return AIiCategoryProviderResolutionContext

    def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiRenderingOutputFormatResolver:
        if category != 'default':
            raise ValueError('Unsupported resolver category: ' + str(category))
        class Resolver(AIiRenderingOutputFormatResolver):
            def resolveFormat(self) -> AIiRenderingOutputFormat:
                return AIsRenderingOutputUtils.usedRenderingOutputFormat()
        return Resolver()
