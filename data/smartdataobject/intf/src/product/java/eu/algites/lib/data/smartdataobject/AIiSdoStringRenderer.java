package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import eu.algites.lib.text.format.AIiTextFormatProfile;

/**
 * Renders a SmartDataObject using an explicitly selected graph-value and
 * reference policy. Implementations must not mutate source objects or resolve
 * defaults when raw values were requested.
 */
public interface AIiSdoStringRenderer {
    /**
     * Identifies the stable profile implemented by this selected renderer.
     * The descriptor is selected by the CPDiscovery category, never by a second
     * caller-provided descriptor in its factory context.
     * @return the immutable text-format profile for this renderer
     */
    AIiTextFormatProfile getTextFormatProfile();
    /**
     * Produces a textual representation using the supplied explicit policies.
     * @param aObject object to render, never null
     * @param aValueMode raw or effective value selection, never null
     * @param aReferenceMode object identity encoding mode, never null
     * @return rendered text, never null
     * @throws IllegalArgumentException if a mode is unsupported by the selected profile
     */
    String render(AIiSmartDataObject aObject, AInSdoFieldValueLoadingMode aValueMode,
            AInTextOutputObjectReferenceMode aReferenceMode);
}
