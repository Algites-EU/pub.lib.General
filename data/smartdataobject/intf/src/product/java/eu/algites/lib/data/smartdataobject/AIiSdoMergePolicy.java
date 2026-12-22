package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.common.object.merging.AIngValueMergeStrategy_1;
import eu.algites.lib.common.object.merging.AIngListMergeStrategy_1;

/** Policy for SDO raw-state merging. Paths are semantic field names of the target.
 * Overrides are free to choose a domain-specific key; by default the sole
 * required unique index is used for strategies matching individual target items.
 * Append/prepend key-overlap rejection strategies can select any single index.
 */
public interface AIiSdoMergePolicy {
    /** Nested SDO behavior. */
    default AIngValueMergeStrategy_1 valueStrategy(String aPath) {
        return AIngValueMergeStrategy_1.MERGE_VALUE;
    }
    /** Mapped lists use indexed merge; other managed lists append distinct entries. */
    default AIngListMergeStrategy_1 listStrategy(String aPath, boolean aMapped) {
        return aMapped ? AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING : AIngListMergeStrategy_1.APPEND_DISTINCT_ITEMS;
    }
    /**
     * Select an index for key-based strategies. Single-target matching requires a required unique
     * index; append/prepend with key-overlap rejection allows any index. Null selects the only
     * eligible index, and ambiguous or missing selections reject the merge.
     * @param aPath semantic target collection path
     * @return explicit index identifier, or null for automatic selection
     */
    default String mergeKeyId(String aPath) { return null; }
    /** Recursively merge matched SDO items in the same graph transaction by default. */
    default AIngValueMergeStrategy_1 matchedItemValueStrategy(String aPath) {
        return AIngValueMergeStrategy_1.MERGE_VALUE;
    }
    /** Default schema-oriented policy. */
    static AIiSdoMergePolicy standard() { return Standard.INSTANCE; }
    enum Standard implements AIiSdoMergePolicy { INSTANCE }
}
