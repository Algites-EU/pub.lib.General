package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;

/** CPDiscovery SPI for creating variants; does not own a binding registry. */
public interface AIiVariantSmartDataObjectFactory extends
        AIiCategoryProviderFactory<AIiVariantSmartDataObject, AIiVariantSmartDataObjectFactoryContext> {
    String CATEGORY = "algites-variant-smart-data-object_1";
}
