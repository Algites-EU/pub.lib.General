package eu.algites.lib.text.format;

import java.util.Objects;
import java.util.Set;

/**
 * Immutable built-in descriptor for JSON/YAML/XML output configuration.
 * @param id stable profile/category identifier
 * @param formatTypeCode extensible text-format code
 * @param referenceEncoding standard object-reference encoding
 * @param diagnostic whether intended for diagnostic display
 * @param supportedModes nonempty set of permitted reference handling modes
 */
public record AIcdStandardTextFormatProfile(
        String id,
        String formatTypeCode,
        AInTextReferenceEncoding referenceEncoding,
        boolean diagnostic,
        Set<AInTextOutputObjectReferenceMode> supportedModes) implements AIiStandardTextFormatProfile {
    /**
     * Validates the complete descriptor; published profiles cannot change after creation.
     * @throws NullPointerException when an obligatory field is null
     * @throws IllegalArgumentException when identifiers are blank or no modes exist
     */
    public AIcdStandardTextFormatProfile {
        if (Objects.requireNonNull(id, "id").isBlank()) throw new IllegalArgumentException("Blank profile ID");
        if (Objects.requireNonNull(formatTypeCode, "formatTypeCode").isBlank())
            throw new IllegalArgumentException("Blank text format code");
        Objects.requireNonNull(referenceEncoding, "referenceEncoding");
        supportedModes = Set.copyOf(Objects.requireNonNull(supportedModes, "supportedModes"));
        if (supportedModes.isEmpty()) throw new IllegalArgumentException("At least one reference mode required");
    }
    /** {@inheritDoc} */
    @Override public String getId() { return id; }
    /** {@inheritDoc} */
    @Override public String getFormatTypeCode() { return formatTypeCode; }
    /** {@inheritDoc} */
    @Override public AInTextReferenceEncoding getReferenceEncoding() { return referenceEncoding; }
    /** {@inheritDoc} */
    @Override public boolean isDiagnostic() { return diagnostic; }
    /** {@inheritDoc} */
    @Override public boolean isReferenceModeSupported(AInTextOutputObjectReferenceMode aMode) {
        return supportedModes.contains(aMode);
    }
}
