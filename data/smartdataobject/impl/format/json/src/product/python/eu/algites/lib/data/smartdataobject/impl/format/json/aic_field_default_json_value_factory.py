"""Deserialize JSON defaults through the ordinary CPDiscovery-selected SDO unmarshaller."""
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aii_field_default_json_value_factory import AIiFieldDefaultJsonValueFactory
from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext
from eu.algites.lib.data.dataobject.aicd_field_default_value import AIcdFieldDefaultValue
from eu.algites.lib.data.smartdataobject.impl.common.aii_field_default_deserialization_binding_registry_factory import AIiFieldDefaultDeserializationBindingRegistryFactory
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_format_binding_provider_factory import AIiSmartDataObjectFormatBindingProviderFactory
from eu.algites.lib.factory.cpdiscovery.aia_category_provider_factory_definition import AIaCategoryProviderFactoryDefinition
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory


@category_provider_factory(provider_id='algites-standard', categories=('json',))
class AIcFieldDefaultJsonValueFactory(AIiFieldDefaultJsonValueFactory):
    def get_implementation_interface_type(self) -> type[AIcdFieldDefaultValue]:
        return AIcdFieldDefaultValue

    def get_context_interface_type(self) -> type[AIiFieldDefaultValueFactoryContext]:
        return AIiFieldDefaultValueFactoryContext

    def create_instance(self, category: str, context: AIiFieldDefaultValueFactoryContext) -> AIcdFieldDefaultValue:
        if category != 'json':
            raise ValueError(f'Unsupported JSON default category: {category}')
        if context is None or len(context.getDefaultArguments()) != 1 or not isinstance(context.getDefaultArguments()[0], str):
            raise ValueError('JSON default requires one non-null JSON argument')
        locType = context.getExpectedType()
        if not isinstance(locType, type) or not issubclass(locType, AIiDataObject):
            raise ValueError(f'JSON default requires an SDO read contract: {locType}')
        locBindings = AIsCategoryProviderDiscovery.get_instance(
            AIaCategoryProviderFactoryDefinition(AIiFieldDefaultDeserializationBindingRegistryFactory),
            AIiFieldDefaultDeserializationBindingRegistryFactory, 'default', context)
        locProvider = AIsCategoryProviderDiscovery.get_instance(
            AIaCategoryProviderFactoryDefinition(AIiSmartDataObjectFormatBindingProviderFactory),
            AIiSmartDataObjectFormatBindingProviderFactory, 'JSON', None)
        locValue = locProvider.createUnmarshaller().unmarshal(context.getDefaultArguments()[0], locType, locBindings)
        if not isinstance(locValue, locType):
            raise ValueError(f'JSON unmarshaller returned an incompatible value for {locType}')
        return AIcdFieldDefaultValue(locValue)
