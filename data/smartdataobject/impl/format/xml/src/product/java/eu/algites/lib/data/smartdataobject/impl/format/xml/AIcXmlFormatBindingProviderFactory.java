package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProvider;
import eu.algites.lib.data.smartdataobject.impl.common.AIiSmartDataObjectFormatBindingProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/**
 * CPDiscovery factory for the built-in XML format metadata and codecs.
 * Retains one immutable, reusable provider per factory instance; the requested
 * category must match that provider's format code exactly.
 */
@AIaCategoryProviderFactory(providerId = "algites-xml", categories = {"XML"})
public final class AIcXmlFormatBindingProviderFactory
        implements AIiSmartDataObjectFormatBindingProviderFactory {
    private final AIiSmartDataObjectFormatBindingProvider provider =
            new AIcXmlFormatBindingProvider();

    /** Initializes the factory's one reusable provider instance. */
    public AIcXmlFormatBindingProviderFactory() { }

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
            throw new IllegalArgumentException("Unsupported XML format category: " + aCategory);
        }
        if (aContext != null) {
            throw new IllegalArgumentException("XML format binding does not accept creation context");
        }
        return provider;
    }
}
