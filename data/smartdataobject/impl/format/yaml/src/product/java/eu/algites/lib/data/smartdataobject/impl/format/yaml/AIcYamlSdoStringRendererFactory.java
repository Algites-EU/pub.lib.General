package eu.algites.lib.data.smartdataobject.impl.format.yaml;

import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactoryContext;
import eu.algites.lib.factory.cpdiscovery.AIaCategoryProviderFactory;

/**
 * CPDiscovery factory for standard YAML, YAML native references and diagnostic YAML.
 * Categories are stable format-profile IDs; the caller supplies the full descriptor.
 */
@AIaCategoryProviderFactory(providerId = "algites-yaml", categories = {
        "yaml-standard-1", "yaml-native-references-1", "yaml-diagnostic-1"})
public final class AIcYamlSdoStringRendererFactory implements AIiSdoStringRendererFactory {

    /** Constructs a stateless ServiceLoader-compatible factory. */
    public AIcYamlSdoStringRendererFactory() { }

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
            case "yaml-standard-1" -> AIsYamlTextFormatProfiles.YAML_STANDARD;
            case "yaml-native-references-1" -> AIsYamlTextFormatProfiles.YAML_NATIVE_REFERENCES;
            case "yaml-diagnostic-1" -> AIsYamlTextFormatProfiles.YAML_DIAGNOSTIC;
            default -> throw new IllegalArgumentException("Unsupported YAML text profile: " + aCategory);
        };
        return new AIcYamlSdoStringRenderer(selected);
    }
}
