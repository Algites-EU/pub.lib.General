package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;

/**
 * Dedicated CPDiscovery SPI selecting text renderers by profile ID, rather
 * than format type. One implementation factory may serve several profiles.
 * Implementations must return the declared renderer and context interface types.
 */
public interface AIiSdoStringRendererFactory extends
        AIiCategoryProviderFactory<AIiSdoStringRenderer, AIiSdoStringRendererFactoryContext> {
}
