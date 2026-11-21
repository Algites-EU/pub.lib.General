package eu.algites.lib.data.smartdataobject.impl.format.yaml;

import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProvider;
import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/**
 * CPDiscovery factory for the built-in YAML format metadata and codecs.
 * Retains one immutable, reusable provider per factory instance; the requested
 * category must match that provider's format code exactly.
 */
@AIaCategoryProviderFactory(providerId = "algites-yaml", categories = {"YAML"})
public final class AIcYamlFormatBindingProviderFactory
        implements AIiSmartDataObjectFormatBindingProviderFactory {
    private final AIiSmartDataObjectFormatBindingProvider provider =
            new AIcYamlFormatBindingProvider();

    /** Initializes the factory's one reusable provider instance. */
    public AIcYamlFormatBindingProviderFactory() { }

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
            throw new IllegalArgumentException("Unsupported YAML format category: " + aCategory);
        }
        if (aContext != null) {
            throw new IllegalArgumentException("YAML format binding does not accept creation context");
        }
        return provider;
    }
}
