package eu.algites.lib.data.smartdataobject.impl.format.xml;

import eu.algites.lib.text.format.*;
import java.util.EnumSet;

/** Standard immutable XML output profiles provided only by this format artifact. */
public final class AIsXmlTextFormatProfiles {
    private static final EnumSet<AInTextOutputObjectReferenceMode> ALL = EnumSet.allOf(AInTextOutputObjectReferenceMode.class);
    private static final EnumSet<AInTextOutputObjectReferenceMode> NONE = EnumSet.of(AInTextOutputObjectReferenceMode.NO_REFERENCES);
    /**
     * XML formatting profile designed for XSD-constrained documents.
     */
    public static final AIiStandardTextFormatProfile XML_XSD = new AIcdStandardTextFormatProfile(
            "xml-xsd-1", AInTextFormatType.XML.code(), AInTextReferenceEncoding.XML_SCHEMA, false, NONE);
    /**
     * XML encoding that exposes object references for diagnostics.
     */
    public static final AIiStandardTextFormatProfile XML_DIAGNOSTIC = new AIcdStandardTextFormatProfile(
            "xml-diagnostic-1", AInTextFormatType.XML.code(), AInTextReferenceEncoding.XML_DIAGNOSTIC, true, ALL);

    private AIsXmlTextFormatProfiles() { throw new AssertionError("Utility class"); }
}
