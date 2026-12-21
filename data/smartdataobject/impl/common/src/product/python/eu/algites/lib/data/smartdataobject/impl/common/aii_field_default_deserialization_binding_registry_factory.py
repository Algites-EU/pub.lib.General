"""Select explicit, purpose-scoped SDO bindings for field default deserialization."""
from eu.algites.lib.data.dataobject.aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory
from .aic_smart_data_object_binding_registry import AIcSmartDataObjectBindingRegistry


class AIiFieldDefaultDeserializationBindingRegistryFactory(
        AIiCategoryProviderFactory[AIcSmartDataObjectBindingRegistry, AIiFieldDefaultValueFactoryContext], abstract=True):
    """Select a registry by expected field type in category 'default'.

    Do not recursively initialize metadata of the owner whose default is being resolved.
    """
