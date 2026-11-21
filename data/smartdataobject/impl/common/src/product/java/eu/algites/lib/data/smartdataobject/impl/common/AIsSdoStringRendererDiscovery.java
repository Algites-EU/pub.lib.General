package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.data.smartdataobject.AIcdSdoStringRendererFactoryContext;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRenderer;
import eu.algites.lib.data.smartdataobject.AIiSdoStringRendererFactory;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;
import eu.algites.lib.text.format.AIiTextFormatProfile;
import java.util.Objects;

/**
 * Thin CPDiscovery bridge for per-profile SDO renderers. It deliberately
 * does not fall back to format-binding marshallers, which cannot represent
 * reference policies or select raw/effective values independently.
 */
public final class AIsSdoStringRendererDiscovery {
    private AIsSdoStringRendererDiscovery() { throw new AssertionError("Utility class"); }

    /**
     * Selects an implementation under the profile ID category.
     * Provider selection follows CPDiscovery defaults and ambiguity rules.
     * @param aProfile requested renderer profile
     * @return a renderer created for the complete profile descriptor
     * @throws RuntimeException when no unambiguous matching provider is registered
     */
    public static AIiSdoStringRenderer createRenderer(AIiTextFormatProfile aProfile) {
        return createRenderer(aProfile, null);
    }

    /**
     * Selects a specific provider or the registry's configured/default provider.
     * @param aProfile requested profile, including custom metadata
     * @param aProviderId optional explicit provider ID; null selects the default
     * @return renderer for the requested profile ID
     * @throws RuntimeException if resolution fails or providers are ambiguous
     */
    public static AIiSdoStringRenderer createRenderer(AIiTextFormatProfile aProfile, String aProviderId) {
        Objects.requireNonNull(aProfile, "profile");
        var locContext = new AIcdSdoStringRendererFactoryContext();
        AIiSdoStringRenderer selected = AIsCategoryProviderDiscovery.getRegistry().getInstance(
                AIiSdoStringRendererFactory.class, aProfile.getId(), aProviderId, locContext);
        if (!selected.getTextFormatProfile().getId().equals(aProfile.getId())
                || !selected.getTextFormatProfile().getFormatTypeCode().equals(aProfile.getFormatTypeCode()))
            throw new IllegalArgumentException("Requested profile does not match the selected renderer category");
        return selected;
    }
}
