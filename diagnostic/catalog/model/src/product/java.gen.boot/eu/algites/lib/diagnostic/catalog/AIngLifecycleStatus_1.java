package eu.algites.lib.diagnostic.catalog;

/**
 * Contract for LifecycleStatus.
 *
 * <p>Canonical identity: eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/LifecycleStatus; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json#/$defs/LifecycleStatus; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json#/$defs/LifecycleStatus; version: 1.</p>
 * <p>Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd}LifecycleStatus; version: 1.</p>
 */
public enum AIngLifecycleStatus_1 implements eu.algites.lib.common.enums.AIiEnumItem<String> {
    /** Exact wire value ACTIVE. */
    ACTIVE(CONST.ENUM_ITEM_CODE___ACTIVE),
    /** Exact wire value DEPRECATED. */
    DEPRECATED(CONST.ENUM_ITEM_CODE___DEPRECATED),
    /** Exact wire value RETIRED. */
    RETIRED(CONST.ENUM_ITEM_CODE___RETIRED);

    /** Compile-time constants for exact schema wire codes. */
    public interface CONST {
        String ENUM_ITEM_CODE___ACTIVE = "ACTIVE";
        String ENUM_ITEM_CODE___DEPRECATED = "DEPRECATED";
        String ENUM_ITEM_CODE___RETIRED = "RETIRED";
    }

    private final String wireCode;

    /** @param aWireCode original typed schema code */
    AIngLifecycleStatus_1(String aWireCode) { wireCode = aWireCode; }

    /** @return the exact typed schema wire value */
    public String code() { return wireCode; }
}
