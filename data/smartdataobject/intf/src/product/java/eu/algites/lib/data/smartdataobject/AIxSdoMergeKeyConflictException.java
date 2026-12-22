package eu.algites.lib.data.smartdataobject;

/** A selected key matches on both sides or a declared unique key would be duplicated. */
public final class AIxSdoMergeKeyConflictException extends AIxSdoMergeConflictException {
    private final String keyId;
    private final Object keyValue;
    public AIxSdoMergeKeyConflictException(String aPath, String aKeyId, Object aKeyValue, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
        keyId = aKeyId;
        keyValue = aKeyValue;
    }
    public String getKeyId() { return keyId; }
    public Object getKeyValue() { return keyValue; }
}
