"""Standard service provider for the RenderingOutputPurposeResolver factory SPI."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_rendering_output_purpose_resolver import AIiRenderingOutputPurposeResolver
from .aii_rendering_output_purpose_resolver_factory import AIiRenderingOutputPurposeResolverFactory
from .aii_rendering_output_purpose import AIiRenderingOutputPurpose
from .ais_rendering_output_utils import AIsRenderingOutputUtils


@category_provider_factory(provider_id='algites-standard', categories=('default',))
class AIcStandardRenderingOutputPurposeResolverFactory(AIiRenderingOutputPurposeResolverFactory):
    """Stateless standard factory; pluggable through CategoryProviderDiscovery."""
    def get_implementation_interface_type(self) -> type[AIiRenderingOutputPurposeResolver]:
        return AIiRenderingOutputPurposeResolver

    def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
        return AIiCategoryProviderResolutionContext

    def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiRenderingOutputPurposeResolver:
        if category != 'default':
            raise ValueError('Unsupported resolver category: ' + str(category))
        class Resolver(AIiRenderingOutputPurposeResolver):
            def resolvePurpose(self) -> AIiRenderingOutputPurpose:
                return AIsRenderingOutputUtils.usedRenderingOutputPurpose()
        return Resolver()
