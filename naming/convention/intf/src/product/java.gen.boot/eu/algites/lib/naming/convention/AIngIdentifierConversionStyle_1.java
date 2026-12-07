package eu.algites.lib.naming.convention;

/**
 * Optional lexical splitting and formatting policy. Custom regex conventions without a conversion style are validation-only. The style, not the naming convention ID, controls conversion.
 *
 * <p>Canonical identity: eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConversionStyle; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/naming/convention/common-naming-conventions_1.jsondef.schema.json#/$defs/IdentifierConversionStyle; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.yamldef.schema.json#/$defs/IdentifierConversionStyle; version: 1.</p>
 * <p>Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd}IdentifierConversionStyle; version: 1.</p>
 */
public enum AIngIdentifierConversionStyle_1 implements eu.algites.lib.common.enums.AIiEnumItem<String> {
    /** Exact wire value lower_flat. */
    LOWER_FLAT(CONST.ENUM_ITEM_CODE__LOWER_FLAT),
    /** Exact wire value upper_flat. */
    UPPER_FLAT(CONST.ENUM_ITEM_CODE__UPPER_FLAT),
    /** Exact wire value lower_snake. */
    LOWER_SNAKE(CONST.ENUM_ITEM_CODE__LOWER_SNAKE),
    /** Exact wire value upper_snake. */
    UPPER_SNAKE(CONST.ENUM_ITEM_CODE__UPPER_SNAKE),
    /** Exact wire value lower_camel. */
    LOWER_CAMEL(CONST.ENUM_ITEM_CODE__LOWER_CAMEL),
    /** Exact wire value upper_camel. */
    UPPER_CAMEL(CONST.ENUM_ITEM_CODE__UPPER_CAMEL),
    /** Exact wire value lower_kebab. */
    LOWER_KEBAB(CONST.ENUM_ITEM_CODE__LOWER_KEBAB),
    /** Exact wire value upper_kebab. */
    UPPER_KEBAB(CONST.ENUM_ITEM_CODE__UPPER_KEBAB);

    /** Compile-time constants for exact schema wire codes. */
    public interface CONST {
        String ENUM_ITEM_CODE__LOWER_FLAT = "lower_flat";
        String ENUM_ITEM_CODE__UPPER_FLAT = "upper_flat";
        String ENUM_ITEM_CODE__LOWER_SNAKE = "lower_snake";
        String ENUM_ITEM_CODE__UPPER_SNAKE = "upper_snake";
        String ENUM_ITEM_CODE__LOWER_CAMEL = "lower_camel";
        String ENUM_ITEM_CODE__UPPER_CAMEL = "upper_camel";
        String ENUM_ITEM_CODE__LOWER_KEBAB = "lower_kebab";
        String ENUM_ITEM_CODE__UPPER_KEBAB = "upper_kebab";
    }

    private final String wireCode;

    /** @param aWireCode original typed schema code */
    AIngIdentifierConversionStyle_1(String aWireCode) { wireCode = aWireCode; }

    /** @return the exact typed schema wire value */
    public String code() { return wireCode; }
}
