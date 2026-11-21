package eu.algites.lib.data.smartdataobject.impl.format.json;

import eu.algites.lib.text.format.*;
import java.util.EnumSet;

/** Standard immutable JSON output profiles provided only by this format artifact. */
public final class AIsJsonTextFormatProfiles {
    private static final EnumSet<AInTextOutputObjectReferenceMode> ALL = EnumSet.allOf(AInTextOutputObjectReferenceMode.class);
    private static final EnumSet<AInTextOutputObjectReferenceMode> NONE = EnumSet.of(AInTextOutputObjectReferenceMode.NO_REFERENCES);
    /**
     * Standard JSON formatting without nonstandard reference markers.
     */
    public static final AIiStandardTextFormatProfile JSON_STANDARD = new AIcdStandardTextFormatProfile(
            "json-standard-1", AInTextFormatType.JSON.code(), AInTextReferenceEncoding.NONE, false, NONE);
    /**
     * JSON profile retaining .NET-compatible object identity.
     */
    public static final AIiStandardTextFormatProfile JSON_DOTNET_PRESERVE = new AIcdStandardTextFormatProfile(
            "json-dotnet-preserve-1", AInTextFormatType.JSON.code(), AInTextReferenceEncoding.JSON_DOTNET, false,
            EnumSet.of(AInTextOutputObjectReferenceMode.ALL_OBJECTS,
                AInTextOutputObjectReferenceMode.CYCLIC_REFERENCES_ONLY,
                AInTextOutputObjectReferenceMode.REPEATED_OBJECTS));
    /**
     * JSON encoding that exposes references for diagnostics.
     */
    public static final AIiStandardTextFormatProfile JSON_DIAGNOSTIC = new AIcdStandardTextFormatProfile(
            "json-diagnostic-1", AInTextFormatType.JSON.code(), AInTextReferenceEncoding.JSON_DIAGNOSTIC, true, ALL);

    private AIsJsonTextFormatProfiles() { throw new AssertionError("Utility class"); }
}
