package eu.algites.lib.naming.convention;

/**
 * Determines how the segment value is interpreted during name construction.
 *
 * <p>Canonical identity: eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValueKind; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/naming/convention/common-naming-conventions_1.jsondef.schema.json#/$defs/NameFragmentsSegmentValueKind; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.yamldef.schema.json#/$defs/NameFragmentsSegmentValueKind; version: 1.</p>
 * <p>Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd}NameFragmentsSegmentValueKind; version: 1.</p>
 */
public enum AIngNameFragmentsSegmentValueKind_1 implements eu.algites.lib.common.enums.AIiEnumItem<String> {
    /** Exact wire value constant_string. */
    CONSTANT_STRING(CONST.ENUM_ITEM_CODE___CONSTANT_STRING),
    /** Exact wire value identifier. */
    IDENTIFIER(CONST.ENUM_ITEM_CODE___IDENTIFIER),
    /** Exact wire value version. */
    VERSION(CONST.ENUM_ITEM_CODE___VERSION),
    /** Exact wire value variable. */
    VARIABLE(CONST.ENUM_ITEM_CODE___VARIABLE);

    /** Compile-time constants for exact schema wire codes. */
    public interface CONST {
        String ENUM_ITEM_CODE___CONSTANT_STRING = "constant_string";
        String ENUM_ITEM_CODE___IDENTIFIER = "identifier";
        String ENUM_ITEM_CODE___VERSION = "version";
        String ENUM_ITEM_CODE___VARIABLE = "variable";
    }

    private final String wireCode;

    /** @param aWireCode original typed schema code */
    AIngNameFragmentsSegmentValueKind_1(String aWireCode) { wireCode = aWireCode; }

    /** @return the exact typed schema wire value */
    public String code() { return wireCode; }
}
