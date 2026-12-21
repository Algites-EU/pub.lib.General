"""CPDiscovery SPI for variant creation."""
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory
from .aii_variant_smart_data_object import AIiVariantSmartDataObject
from .aii_variant_smart_data_object_factory_context import AIiVariantSmartDataObjectFactoryContext

class AIiVariantSmartDataObjectFactory(AIiCategoryProviderFactory[AIiVariantSmartDataObject, AIiVariantSmartDataObjectFactoryContext], abstract=True):
    CATEGORY = 'algites-variant-smart-data-object_1'
