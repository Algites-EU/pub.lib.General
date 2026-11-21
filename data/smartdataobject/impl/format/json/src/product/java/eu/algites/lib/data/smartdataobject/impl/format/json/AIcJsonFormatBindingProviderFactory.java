package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProvider;
import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/**
 * CPDiscovery factory for the built-in JSON format metadata and codecs.
 * Retains one immutable, reusable provider per factory instance; the requested
 * category must match that provider's format code exactly.
 */
@AIaCategoryProviderFactory(providerId = "algites-json", categories = {"JSON"})
public final class AIcJsonFormatBindingProviderFactory
        implements AIiSmartDataObjectFormatBindingProviderFactory {
    private final AIiSmartDataObjectFormatBindingProvider provider =
            new AIcJsonFormatBindingProvider();

    /** Initializes the factory's one reusable provider instance. */
    public AIcJsonFormatBindingProviderFactory() { }

    /** {@inheritDoc} */
    @Override public Class<AIiSmartDataObjectFormatBindingProvider> getImplementationInterfaceType() {
        return AIiSmartDataObjectFormatBindingProvider.class;
    }

    /** {@inheritDoc} */
    @Override public Class<AIiCategoryProviderResolutionContext> getContextInterfaceType() {
        return AIiCategoryProviderResolutionContext.class;
    }

    /** {@inheritDoc} */
    @Override public AIiSmartDataObjectFormatBindingProvider createInstance(
            String aCategory, AIiCategoryProviderResolutionContext aContext) {
        if (!provider.getFormatId().equals(aCategory)) {
            throw new IllegalArgumentException("Unsupported JSON format category: " + aCategory);
        }
        if (aContext != null) {
            throw new IllegalArgumentException("JSON format binding does not accept creation context");
        }
        return provider;
    }
}
