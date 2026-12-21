"""Standard service provider for the RenderingOutputLocaleResolver factory SPI."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_rendering_output_locale_resolver import AIiRenderingOutputLocaleResolver
from .aii_rendering_output_locale_resolver_factory import AIiRenderingOutputLocaleResolverFactory
from .ais_rendering_output_utils import AIsRenderingOutputUtils


@category_provider_factory(provider_id='algites-standard', categories=('default',))
class AIcStandardRenderingOutputLocaleResolverFactory(AIiRenderingOutputLocaleResolverFactory):
    """Stateless standard factory; pluggable through CategoryProviderDiscovery."""
    def get_implementation_interface_type(self) -> type[AIiRenderingOutputLocaleResolver]:
        return AIiRenderingOutputLocaleResolver

    def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
        return AIiCategoryProviderResolutionContext

    def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiRenderingOutputLocaleResolver:
        if category != 'default':
            raise ValueError('Unsupported resolver category: ' + str(category))
        class Resolver(AIiRenderingOutputLocaleResolver):
            def resolveLocale(self) -> str:
                return AIsRenderingOutputUtils.usedRenderingOutputLocale()
        return Resolver()
