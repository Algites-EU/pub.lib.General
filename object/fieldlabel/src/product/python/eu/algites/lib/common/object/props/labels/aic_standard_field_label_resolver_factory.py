"""Standard service provider for the FieldLabelResolver factory SPI."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_field_label_resolver import AIiFieldLabelResolver
from .aii_field_label_resolver_factory import AIiFieldLabelResolverFactory

class _DefaultLabelResolver(AIiFieldLabelResolver):
    def resolveLabel(self, aOwnerClass: type, aFieldName: str, aOutputPurpose, aOutputFormat, aOutputLocale) -> str | None:
        return None


@category_provider_factory(provider_id='algites-standard', categories=('default',))
class AIcStandardFieldLabelResolverFactory(AIiFieldLabelResolverFactory):
    """Stateless standard factory; pluggable through CategoryProviderDiscovery."""
    def get_implementation_interface_type(self) -> type[AIiFieldLabelResolver]:
        return AIiFieldLabelResolver

    def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
        return AIiCategoryProviderResolutionContext

    def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiFieldLabelResolver:
        if category != 'default':
            raise ValueError('Unsupported resolver category: ' + str(category))
        return _DefaultLabelResolver()
