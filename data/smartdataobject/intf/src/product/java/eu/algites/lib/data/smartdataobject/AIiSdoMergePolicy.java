package eu.algites.lib.data.smartdataobject;

/** Policy for SDO raw-state merging. Paths are semantic field names of the target.
 * Overrides are free to choose a domain-specific key; by default the sole
 * required unique index is used, otherwise MERGE_BY_KEY is rejected.
 */
public interface AIiSdoMergePolicy {
    /** Nested SDO behavior. */
    default AInSdoMergeObjectStrategy objectStrategy(String path) {
        return AInSdoMergeObjectStrategy.RECURSIVE;
    }
    /** Mapped lists use indexed merge; other managed lists append distinct entries. */
    default AInSdoMergeListStrategy listStrategy(String path, boolean mapped) {
        return mapped ? AInSdoMergeListStrategy.MERGE_BY_KEY : AInSdoMergeListStrategy.APPEND_DISTINCT;
    }
    /** Explicit index identifier, or null to require an unambiguous single unique key. */
    default String mergeKeyId(String path) { return null; }
    /** Recursively merge matched SDO items by default, on a detached work item. */
    default AInSdoMergeMatchedItemStrategy matchedItemStrategy(String path) {
        return AInSdoMergeMatchedItemStrategy.RECURSIVE;
    }
    /** Default schema-oriented policy. */
    static AIiSdoMergePolicy standard() { return Standard.INSTANCE; }
    enum Standard implements AIiSdoMergePolicy { INSTANCE }
}
