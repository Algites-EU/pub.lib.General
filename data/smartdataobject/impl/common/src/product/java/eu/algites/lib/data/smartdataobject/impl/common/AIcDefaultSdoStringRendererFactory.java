package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactoryContext;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;

/** CPDiscovery factory for the format-independent, always-available SDO output profile. */
@AIaCategoryProviderFactory(providerId = "algites-sdo-default-output",
        categories = {"algites-sdo-default-output_1"})
public final class AIcDefaultSdoStringRendererFactory implements AIiSdoStringRendererFactory {
    /** Creates a stateless renderer factory. */
    public AIcDefaultSdoStringRendererFactory() { }
    /** {@inheritDoc} */
    @Override public Class<AIiSdoStringRenderer> getImplementationInterfaceType() {
        return AIiSdoStringRenderer.class;
    }
    /** {@inheritDoc} */
    @Override public Class<AIiSdoStringRendererFactoryContext> getContextInterfaceType() {
        return AIiSdoStringRendererFactoryContext.class;
    }
    /** {@inheritDoc} */
    @Override public AIiSdoStringRenderer createInstance(String aCategory,
            AIiSdoStringRendererFactoryContext aContext) {
        if (!AIsSdoStringRenderingDefaults.BUILTIN_DEFAULT_PROFILE.getId().equals(aCategory))
            throw new IllegalArgumentException("Unsupported built-in SDO category: " + aCategory);
        return new AIcDefaultSdoStringRenderer();
    }
}
