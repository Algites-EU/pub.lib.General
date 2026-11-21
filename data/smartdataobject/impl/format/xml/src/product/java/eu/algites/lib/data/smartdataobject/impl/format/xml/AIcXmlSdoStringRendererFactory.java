package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactoryContext;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;

/**
 * Registers the XML diagnostic graph dialect with CPDiscovery.
 * XSD-backed XML output is intentionally not registered by this common module,
 * because it requires a schema binding supplied by a format-specific provider.
 */
@AIaCategoryProviderFactory(providerId = "algites-xml-diagnostic", categories = {"xml-diagnostic-1"})
public final class AIcXmlSdoStringRendererFactory implements AIiSdoStringRendererFactory {
    /** Creates a stateless diagnostic XML factory for Java ServiceLoader. */
    public AIcXmlSdoStringRendererFactory() { }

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
        eu.algites.lib.text.format.AIiTextFormatProfile selected = switch (aCategory) {
            case "xml-diagnostic-1" -> AIsXmlTextFormatProfiles.XML_DIAGNOSTIC;
            default -> throw new IllegalArgumentException("Unsupported XML text profile: " + aCategory);
        };
        return new AIcXmlSdoStringRenderer(selected);
    }
}
