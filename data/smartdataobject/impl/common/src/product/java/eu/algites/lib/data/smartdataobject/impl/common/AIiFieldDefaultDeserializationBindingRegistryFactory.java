package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.dataobject.AIiFieldDefaultValueFactoryContext;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;

/**
 * Supplies the explicitly selected SDO bindings needed to deserialize a field default.
 * The category is "default". Implementations select a purpose-scoped registry using
 * the expected field type. They must not register the owner currently being initialized
 * or otherwise recursively load its metadata.
 */
public interface AIiFieldDefaultDeserializationBindingRegistryFactory extends
        AIiCategoryProviderFactory<AIiSmartDataObjectBindingRegistry, AIiFieldDefaultValueFactoryContext> {
}
