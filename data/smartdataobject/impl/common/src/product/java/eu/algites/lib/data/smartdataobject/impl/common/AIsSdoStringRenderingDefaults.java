package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.text.format.AIcdStandardTextFormatProfile;
import eu.algites.lib.text.format.AInTextReferenceEncoding;
import eu.algites.lib.text.format.AInTextOutputObjectReferenceMode;
import java.util.EnumSet;
import eu.algites.lib.text.format.AIiTextFormatProfile;
import java.util.Objects;

/**
 * Process/classloader-scoped text-rendering default, independent of wire
 * marshalling. The volatile descriptor is read atomically by all threads.
 */
public final class AIsSdoStringRenderingDefaults {
    /** Always available, technology-independent diagnostic profile. */
    public static final AIiTextFormatProfile BUILTIN_DEFAULT_PROFILE = new AIcdStandardTextFormatProfile(
            "algites-sdo-default-output_1", "ALGITES_SDO", AInTextReferenceEncoding.NONE, true,
            EnumSet.allOf(AInTextOutputObjectReferenceMode.class));
    private static volatile AIiTextFormatProfile defaultProfile = BUILTIN_DEFAULT_PROFILE;
    private AIsSdoStringRenderingDefaults() { throw new AssertionError("Utility class"); }

    /**
     * Returns the current process default for diagnostic SDO toString output.
     * @return non-null immutable or caller-managed profile descriptor
     */
    public static AIiTextFormatProfile getDefaultProfile() { return defaultProfile; }

    /**
     * Replaces the default for subsequent render operations; does not affect
     * marshalling or unmarshalling. Callers should supply immutable profiles.
     * @param aProfile new profile, required to have a nonblank ID and format code
     * @throws NullPointerException when profile or one of its identifying fields is null
     * @throws IllegalArgumentException when a required identifier is blank
     */
    public static void setDefaultProfile(AIiTextFormatProfile aProfile) {
        Objects.requireNonNull(aProfile, "profile");
        if (Objects.requireNonNull(aProfile.getId(), "profile ID").isBlank()
                || Objects.requireNonNull(aProfile.getFormatTypeCode(), "format code").isBlank())
            throw new IllegalArgumentException("Invalid text profile identifier or format code");
        defaultProfile = aProfile;
    }
}
