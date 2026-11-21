package eu.algites.lib.text.format;

/**
 * Format-independent identifier and syntax code for a text-rendering profile.
 * The profile ID is also the CPDiscovery category for renderer selection.
 * Custom format providers may define additional immutable profile properties.
 */
public interface AIiTextFormatProfile {
    /**
     * Returns the stable semantic identifier shared by providers implementing this profile.
     * @return nonblank profile ID, for example {@code json-diagnostic-1}
     */
    String getId();

    /**
     * Returns the open-ended syntax code; additional formats need not modify an enum.
     * @return nonblank format code, for example {@code JSON}, {@code YAML}, or {@code XML}
     */
    String getFormatTypeCode();
}
