package eu.algites.lib.text.format;

/**
 * Additional formatting conventions understood by the built-in Algites JSON,
 * YAML and XML text renderers. Third-party profiles may extend the general
 * {@link AIiTextFormatProfile} independently of this interface.
 */
public interface AIiStandardTextFormatProfile extends AIiTextFormatProfile {
    /**
     * Returns the standard encoding policy for shared/cyclic object references.
     * @return non-null reference-encoding strategy
     */
    AInTextReferenceEncoding getReferenceEncoding();

    /**
     * Indicates that the output is intended for debugging rather than interchange.
     * @return true for diagnostic profiles
     */
    boolean isDiagnostic();

    /**
     * Checks whether the specified object reference mode is permitted by this profile.
     * @param aMode requested object reference mode
     * @return true when this profile supports that mode
     */
    boolean isReferenceModeSupported(AInTextOutputObjectReferenceMode aMode);
}
