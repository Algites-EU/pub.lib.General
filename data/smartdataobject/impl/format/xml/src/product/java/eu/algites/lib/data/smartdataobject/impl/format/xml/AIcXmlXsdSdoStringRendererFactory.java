package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactoryContext;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;

/**
 * CPDiscovery provider for XML text based on actual XMLDEFS QName metadata.
 * The schema-oriented profile is deliberately isolated from diagnostic XML
 * and supports only the no-reference representation.
 */
@AIaCategoryProviderFactory(providerId = "algites-xml-xsd", categories = {"xml-xsd-1"})
public final class AIcXmlXsdSdoStringRendererFactory implements AIiSdoStringRendererFactory {
    /** Creates a ServiceLoader-compatible factory with no mutable state. */
    public AIcXmlXsdSdoStringRendererFactory() { }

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
        if (!"xml-xsd-1".equals(aCategory))
            throw new IllegalArgumentException("Unsupported XSD XML profile: " + aCategory);
        return new AIcXmlXsdSdoStringRenderer(AIsXmlTextFormatProfiles.XML_XSD);
    }
}
