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
    def get_implementation_interface_type(self):
        return AIcdFieldDefaultValue

    def get_context_interface_type(self):
        return AIiFieldDefaultValueFactoryContext

    def create_instance(self, aCategory: str, aContext: AIiFieldDefaultValueFactoryContext):
        if aCategory != 'json':
            raise ValueError(f'Unsupported JSON default category: {aCategory}')
        if aContext is None or len(aContext.default_arguments) != 1 or not isinstance(aContext.default_arguments[0], str):
            raise ValueError('JSON default requires one non-null JSON argument')
        locType = aContext.expected_type
        if not isinstance(locType, type) or not issubclass(locType, AIiDataObject):
            raise ValueError(f'JSON default requires an SDO read contract: {locType}')
        locBindings = AIsCategoryProviderDiscovery.get_instance(
            AIaCategoryProviderFactoryDefinition(AIiFieldDefaultDeserializationBindingRegistryFactory),
            AIiFieldDefaultDeserializationBindingRegistryFactory, 'default', aContext)
        locProvider = AIsCategoryProviderDiscovery.get_instance(
            AIaCategoryProviderFactoryDefinition(AIiSmartDataObjectFormatBindingProviderFactory),
            AIiSmartDataObjectFormatBindingProviderFactory, 'JSON', None)
        locValue = locProvider.createUnmarshaller().unmarshal(aContext.default_arguments[0], locType, locBindings)
        if not isinstance(locValue, locType):
            raise ValueError(f'JSON unmarshaller returned an incompatible value for {locType}')
        return AIcdFieldDefaultValue(locValue)
