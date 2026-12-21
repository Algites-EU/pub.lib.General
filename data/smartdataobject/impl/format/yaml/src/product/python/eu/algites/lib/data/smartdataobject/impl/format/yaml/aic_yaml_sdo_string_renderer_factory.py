"""CPDiscovery factory for the standard, native-reference and diagnostic YAML profiles."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from .aic_yaml_sdo_string_renderer import AIcYamlSdoStringRenderer
from .ais_yaml_text_format_profiles import AIsYamlTextFormatProfiles


@category_provider_factory(provider_id='algites-yaml', categories=(
    'yaml-standard-1', 'yaml-native-references-1', 'yaml-diagnostic-1'))
class AIcYamlSdoStringRendererFactory(AIiSdoStringRendererFactory):
    """Resolve the full requested YAML descriptor using its exact category."""

    def get_implementation_interface_type(self) -> type[AIiSdoStringRenderer]:
        """Return the renderer interface."""
        return AIiSdoStringRenderer

    def get_context_interface_type(self) -> type[AIiSdoStringRendererFactoryContext]:
        """Return the typed profile context interface."""
        return AIiSdoStringRendererFactoryContext

    def create_instance(self, category: str, context: AIiSdoStringRendererFactoryContext) -> AIiSdoStringRenderer:
        """Select the unique built-in profile defined by the category."""
        profiles = {
            'yaml-standard-1': AIsYamlTextFormatProfiles.YAML_STANDARD,
            'yaml-native-references-1': AIsYamlTextFormatProfiles.YAML_NATIVE_REFERENCES,
            'yaml-diagnostic-1': AIsYamlTextFormatProfiles.YAML_DIAGNOSTIC,
        }
        if category not in profiles:
            raise ValueError(f'Unsupported YAML renderer category: {category}')
        return AIcYamlSdoStringRenderer(profiles[category])
