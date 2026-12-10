package eu.algites.lib.diagnostic.catalog;

/**
 * Contract for DiagnosticInformationParameterType.
 *
 * <p>Canonical identity: eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterType; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json#/$defs/DiagnosticInformationParameterType; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json#/$defs/DiagnosticInformationParameterType; version: 1.</p>
 * <p>Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd}DiagnosticInformationParameterType; version: 1.</p>
 */
public enum AIngDiagnosticInformationParameterType_1 implements eu.algites.lib.common.enums.AIiEnumItem<String> {
    /** Exact wire value STRING. */
    STRING(CONST.ENUM_ITEM_CODE___STRING),
    /** Exact wire value INTEGER. */
    INTEGER(CONST.ENUM_ITEM_CODE___INTEGER),
    /** Exact wire value NUMBER. */
    NUMBER(CONST.ENUM_ITEM_CODE___NUMBER),
    /** Exact wire value BOOLEAN. */
    BOOLEAN(CONST.ENUM_ITEM_CODE___BOOLEAN);

    /** Compile-time constants for exact schema wire codes. */
    public interface CONST {
        String ENUM_ITEM_CODE___STRING = "STRING";
        String ENUM_ITEM_CODE___INTEGER = "INTEGER";
        String ENUM_ITEM_CODE___NUMBER = "NUMBER";
        String ENUM_ITEM_CODE___BOOLEAN = "BOOLEAN";
    }

    private final String wireCode;

    /** @param aWireCode original typed schema code */
    AIngDiagnosticInformationParameterType_1(String aWireCode) { wireCode = aWireCode; }

    /** @return the exact typed schema wire value */
    public String code() { return wireCode; }
}
