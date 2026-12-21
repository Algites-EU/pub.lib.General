"""Default CPDiscovery variant SDO factory."""
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object_factory import AIiVariantSmartDataObjectFactory
from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object_factory_context import AIiVariantSmartDataObjectFactoryContext
from eu.algites.lib.data.smartdataobject.aii_variant_smart_data_object import AIiVariantSmartDataObject
from .aic_variant_smart_data_object import AIcVariantSmartDataObject

@category_provider_factory(provider_id='algites-default', categories=(AIiVariantSmartDataObjectFactory.CATEGORY,))
class AIcStandardVariantSmartDataObjectFactory(AIiVariantSmartDataObjectFactory):
    def get_implementation_interface_type(self) -> type[AIiVariantSmartDataObject]: return AIiVariantSmartDataObject
    def get_context_interface_type(self) -> type[AIiVariantSmartDataObjectFactoryContext]: return AIiVariantSmartDataObjectFactoryContext
    def create_instance(self, category: str, context: AIiVariantSmartDataObjectFactoryContext) -> AIiVariantSmartDataObject:
        if category != self.CATEGORY: raise ValueError('Unsupported variant category')
        result = AIcVariantSmartDataObject(context.getSchemaIdentity(), context.getTypedObject())
        identity = context.getSchemaIdentity()
        actual = result.getSchemaIdentity()
        if identity is not None and (actual is None or
                (identity.schema_id, identity.schema_version) != (actual.schema_id, actual.schema_version)):
            raise ValueError('Explicit identity does not match typed delegate')
        return result
