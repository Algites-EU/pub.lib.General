"""CPDiscovery provider for XMLDEFS-backed XML text, not graph diagnostics."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from .aic_xml_xsd_sdo_string_renderer import AIcXmlXsdSdoStringRenderer
from .ais_xml_text_format_profiles import AIsXmlTextFormatProfiles


@category_provider_factory(provider_id='algites-xml-xsd', categories=('xml-xsd-1',))
class AIcXmlXsdSdoStringRendererFactory(AIiSdoStringRendererFactory):
    """Select a schema-aware XML renderer by the exact profile-ID category."""

    def get_implementation_interface_type(self) -> type[AIiSdoStringRenderer]:
        """Return the stable renderer interface."""
        return AIiSdoStringRenderer

    def get_context_interface_type(self) -> type[AIiSdoStringRendererFactoryContext]:
        """Return the typed CPDiscovery selection context."""
        return AIiSdoStringRendererFactoryContext

    def create_instance(self, category: str, context: AIiSdoStringRendererFactoryContext) -> AIiSdoStringRenderer:
        """Reject unrelated profiles rather than pretending they are XSD XML."""
        if category != 'xml-xsd-1':
            raise ValueError('Unsupported XSD XML profile: ' + str(category))
        return AIcXmlXsdSdoStringRenderer(AIsXmlTextFormatProfiles.XML_XSD)
