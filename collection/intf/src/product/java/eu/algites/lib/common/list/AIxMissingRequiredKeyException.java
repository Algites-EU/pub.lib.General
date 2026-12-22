package eu.algites.lib.common.list;

/** A required index key could not be extracted. */
public final class AIxMissingRequiredKeyException extends IllegalArgumentException {
    private final String keyId;
    public AIxMissingRequiredKeyException(String aKeyId) {
        super("Missing required key from " + aKeyId);
        keyId = aKeyId;
    }
    public String getKeyId() { return keyId; }
}
