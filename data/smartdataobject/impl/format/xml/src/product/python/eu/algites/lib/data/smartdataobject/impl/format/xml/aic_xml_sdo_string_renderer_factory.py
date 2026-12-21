"""CPDiscovery factory for the non-wire, diagnostic XML SDO graph format."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from .aic_xml_sdo_string_renderer import AIcXmlSdoStringRenderer
from .ais_xml_text_format_profiles import AIsXmlTextFormatProfiles


@category_provider_factory(provider_id='algites-xml-diagnostic', categories=('xml-diagnostic-1',))
class AIcXmlSdoStringRendererFactory(AIiSdoStringRendererFactory):
    """Build a diagnostic XML renderer for the exact requested profile ID."""

    def get_implementation_interface_type(self) -> type[AIiSdoStringRenderer]:
        """Return the renderer SPI."""
        return AIiSdoStringRenderer

    def get_context_interface_type(self) -> type[AIiSdoStringRendererFactoryContext]:
        """Return the typed factory context."""
        return AIiSdoStringRendererFactoryContext

    def create_instance(self, category: str, context: AIiSdoStringRendererFactoryContext) -> AIiSdoStringRenderer:
        """Select the unique built-in profile defined by the category."""
        profiles = {
            'xml-diagnostic-1': AIsXmlTextFormatProfiles.XML_DIAGNOSTIC,
        }
        if category not in profiles:
            raise ValueError(f'Unsupported XML renderer category: {category}')
        return AIcXmlSdoStringRenderer(profiles[category])
