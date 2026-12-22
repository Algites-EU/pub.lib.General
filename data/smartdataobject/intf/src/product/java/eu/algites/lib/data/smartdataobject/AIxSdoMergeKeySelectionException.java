package eu.algites.lib.data.smartdataobject;

/** The requested merge key is missing, ambiguous or unsuitable. */
public final class AIxSdoMergeKeySelectionException extends AIxSdoMergeConflictException {
    private final String keyId;
    public AIxSdoMergeKeySelectionException(String aPath, String aKeyId, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
        keyId = aKeyId;
    }
    public String getKeyId() { return keyId; }
}
