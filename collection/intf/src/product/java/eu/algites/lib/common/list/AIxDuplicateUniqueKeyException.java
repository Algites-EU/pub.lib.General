package eu.algites.lib.common.list;

/** A non-null unique index key would be duplicated. */
public final class AIxDuplicateUniqueKeyException extends IllegalArgumentException {
    private final String keyId;
    private final Object keyValue;
    public AIxDuplicateUniqueKeyException(String aKeyId, Object aKeyValue) {
        super("Duplicate unique key for " + aKeyId + ": " + aKeyValue);
        keyId = aKeyId;
        keyValue = aKeyValue;
    }
    public String getKeyId() { return keyId; }
    public Object getKeyValue() { return keyValue; }
}
