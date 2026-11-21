package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/**
 * Specialized CPDiscovery factory for schema-aware SDO format bindings.
 * The category is the provider's stable format ID. No factory-specific
 * creation context is needed; callers pass {@code null}.
 * Implementations may retain a single stateless binding provider for reuse.
 */
public interface AIiSmartDataObjectFormatBindingProviderFactory extends
        AIiCategoryProviderFactory<AIiSmartDataObjectFormatBindingProvider,
                AIiCategoryProviderResolutionContext> {
}
