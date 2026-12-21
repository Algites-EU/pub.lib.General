"""Variant creation context contract."""
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext

class AIiVariantSmartDataObjectFactoryContext(AIiCategoryProviderResolutionContext, abstract=True):
    def getSchemaIdentity(self): raise NotImplementedError
    def getTypedObject(self): raise NotImplementedError
