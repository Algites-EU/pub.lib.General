package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactoryContext;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;

/**
 * ClassLoader-discoverable factory for all built-in JSON text profile IDs.
 * The selected category must match the complete profile descriptor.
 */
@AIaCategoryProviderFactory(providerId = "algites-json", categories = {
        "json-standard-1", "json-dotnet-preserve-1", "json-diagnostic-1"})
public final class AIcJsonSdoStringRendererFactory implements AIiSdoStringRendererFactory {

    /** Initializes a stateless renderer factory for ServiceLoader. */
    public AIcJsonSdoStringRendererFactory() { }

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
            case "json-standard-1" -> AIsJsonTextFormatProfiles.JSON_STANDARD;
            case "json-dotnet-preserve-1" -> AIsJsonTextFormatProfiles.JSON_DOTNET_PRESERVE;
            case "json-diagnostic-1" -> AIsJsonTextFormatProfiles.JSON_DIAGNOSTIC;
            default -> throw new IllegalArgumentException("Unsupported JSON text profile: " + aCategory);
        };
        return new AIcJsonSdoStringRenderer(selected);
    }
}
