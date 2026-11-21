"""CPDiscovery renderer resolution without silently falling back to a wire codec."""
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.data.smartdataobject.aii_sdo_string_renderer_factory import AIiSdoStringRendererFactory
from eu.algites.lib.data.smartdataobject.aicd_sdo_string_renderer_factory_context import AIcdSdoStringRendererFactoryContext

class AIsSdoStringRendererDiscovery:
    """Resolve one renderer from the exact profile-ID category."""

    @staticmethod
    def createRenderer(aProfile, aProviderId=None):
        """Use explicit provider, configured default, or the sole registered provider."""
        context = AIcdSdoStringRendererFactoryContext()
        registry = AIsCategoryProviderDiscovery._registry
        if registry is None:
            from eu.algites.lib.factory.cpdiscovery.aix_category_provider_unavailable_exception import AIxCategoryProviderUnavailableException
            raise AIxCategoryProviderUnavailableException('No CategoryProvider registry configured')
        selected = registry.get_instance(AIiSdoStringRendererFactory, aProfile.getId(), context, aProviderId)
        actual = selected.getTextFormatProfile()
        if actual.getId() != aProfile.getId() or actual.getFormatTypeCode() != aProfile.getFormatTypeCode():
            raise ValueError('Requested profile does not match the selected renderer category')
        return selected
