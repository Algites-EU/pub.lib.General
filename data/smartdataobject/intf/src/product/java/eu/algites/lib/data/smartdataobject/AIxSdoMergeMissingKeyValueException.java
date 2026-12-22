package eu.algites.lib.data.smartdataobject;

/** A required key value is absent. */
public final class AIxSdoMergeMissingKeyValueException extends AIxSdoMergeConflictException {
    private final String keyId;
    public AIxSdoMergeMissingKeyValueException(String aPath, String aKeyId, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
        keyId = aKeyId;
    }
    public String getKeyId() { return keyId; }
}
