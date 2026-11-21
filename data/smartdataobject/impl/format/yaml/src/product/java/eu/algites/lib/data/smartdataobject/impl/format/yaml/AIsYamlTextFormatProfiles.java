package eu.algites.lib.data.smartdataobject.impl.format.yaml;

import eu.algites.lib.text.format.*;
import java.util.EnumSet;

/** Standard immutable YAML output profiles provided only by this format artifact. */
public final class AIsYamlTextFormatProfiles {
    private static final EnumSet<AInTextOutputObjectReferenceMode> ALL = EnumSet.allOf(AInTextOutputObjectReferenceMode.class);
    private static final EnumSet<AInTextOutputObjectReferenceMode> NONE = EnumSet.of(AInTextOutputObjectReferenceMode.NO_REFERENCES);
    /**
     * Standard YAML formatting profile.
     */
    public static final AIiStandardTextFormatProfile YAML_STANDARD = new AIcdStandardTextFormatProfile(
            "yaml-standard-1", AInTextFormatType.YAML.code(), AInTextReferenceEncoding.NONE, false, NONE);
    /**
     * YAML profile preserving shared references with anchors and aliases.
     */
    public static final AIiStandardTextFormatProfile YAML_NATIVE_REFERENCES = new AIcdStandardTextFormatProfile(
            "yaml-native-references-1", AInTextFormatType.YAML.code(), AInTextReferenceEncoding.YAML_NATIVE, false, ALL);
    /**
     * YAML profile exposing references for diagnostic purposes.
     */
    public static final AIiStandardTextFormatProfile YAML_DIAGNOSTIC = new AIcdStandardTextFormatProfile(
            "yaml-diagnostic-1", AInTextFormatType.YAML.code(), AInTextReferenceEncoding.YAML_NATIVE, true, ALL);

    private AIsYamlTextFormatProfiles() { throw new AssertionError("Utility class"); }
}
