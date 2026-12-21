"""Default SDO renderer factory with no format-specific imports."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory_context import AIiSdoStringRendererFactoryContext
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer import AIiSdoStringRenderer
from .aic_default_sdo_string_renderer import AIcDefaultSdoStringRenderer

@category_provider_factory(provider_id='algites-sdo-default-output', categories=('algites-sdo-default-output_1',))
class AIcDefaultSdoStringRendererFactory(AIiSdoStringRendererFactory):
    """Construct the common placeholder renderer from its category."""
    def get_implementation_interface_type(self) -> type[AIiSdoStringRenderer]:
        return AIiSdoStringRenderer

    def get_context_interface_type(self) -> type[AIiSdoStringRendererFactoryContext]:
        return AIiSdoStringRendererFactoryContext

    def create_instance(self, category: str, context: AIiSdoStringRendererFactoryContext) -> AIiSdoStringRenderer:
        if category != 'algites-sdo-default-output_1':
            raise ValueError('Unsupported common renderer category: ' + str(category))
        return AIcDefaultSdoStringRenderer()
