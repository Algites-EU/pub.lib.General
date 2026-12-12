package eu.algites.lib.common.object.merging;

/**
 * Controls how an existing object and an incoming object are combined.
 *
 * <p>Canonical identity: eu.algites.lib.common.object.merging.value-merge-strategy; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/common/object/merging/value-merge-strategy_1.jsondef.schema.json; version: 1.</p>
 * <p>Equivalent schema identity: https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/common/object/merging/value-merge-strategy_1.yamldef.schema.json; version: 1.</p>
 * <p>Equivalent schema identity: {https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/common/object/merging/value-merge-strategy_1.xsd}ValueMergeStrategy; version: 1.</p>
 */
public enum AIngValueMergeStrategy_1 implements eu.algites.lib.common.enums.AIiEnumItem<String> {
    /** Replace the value in its owning slot with the incoming value. For reference types, assign the incoming reference without modifying either referenced object. Exact wire value replace_value. */
    REPLACE_VALUE(CONST.ENUM_ITEM_CODE___REPLACE_VALUE),
    /** Preserve the existing object and merge incoming content according to the applicable type-specific policy. Exact wire value merge_value. */
    MERGE_VALUE(CONST.ENUM_ITEM_CODE___MERGE_VALUE);

    /** Compile-time constants for exact schema wire codes. */
    public interface CONST {
        /** Replace the value in its owning slot with the incoming value. For reference types, assign the incoming reference without modifying either referenced object. */
        String ENUM_ITEM_CODE___REPLACE_VALUE = "replace_value";
        /** Preserve the existing object and merge incoming content according to the applicable type-specific policy. */
        String ENUM_ITEM_CODE___MERGE_VALUE = "merge_value";
    }

    private final String wireCode;

    /** @param aWireCode original typed schema code */
    AIngValueMergeStrategy_1(String aWireCode) { wireCode = aWireCode; }

    /** @return the exact typed schema wire value */
    public String code() { return wireCode; }
}
