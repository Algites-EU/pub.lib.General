"""CPDiscovery factory for built-in JSON SDO diagnostic and standard profiles."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from .aic_json_sdo_string_renderer import AIcJsonSdoStringRenderer
from .ais_json_text_format_profiles import AIsJsonTextFormatProfiles


@category_provider_factory(provider_id='algites-json', categories=(
    'json-standard-1', 'json-dotnet-preserve-1', 'json-diagnostic-1'))
class AIcJsonSdoStringRendererFactory(AIiSdoStringRendererFactory):
    """Create an isolated JSON renderer configured with the supplied profile."""

    def get_implementation_interface_type(self) -> type[AIiSdoStringRenderer]:
        """Identify the public renderer SPI."""
        return AIiSdoStringRenderer

    def get_context_interface_type(self) -> type[AIiSdoStringRendererFactoryContext]:
        """Identify the typed profile descriptor context."""
        return AIiSdoStringRendererFactoryContext

    def create_instance(self, category: str, context: AIiSdoStringRendererFactoryContext) -> AIiSdoStringRenderer:
        """Select the unique built-in profile defined by the category."""
        profiles = {
            'json-standard-1': AIsJsonTextFormatProfiles.JSON_STANDARD,
            'json-dotnet-preserve-1': AIsJsonTextFormatProfiles.JSON_DOTNET_PRESERVE,
            'json-diagnostic-1': AIsJsonTextFormatProfiles.JSON_DIAGNOSTIC,
        }
        if category not in profiles:
            raise ValueError(f'Unsupported JSON renderer category: {category}')
        return AIcJsonSdoStringRenderer(profiles[category])
