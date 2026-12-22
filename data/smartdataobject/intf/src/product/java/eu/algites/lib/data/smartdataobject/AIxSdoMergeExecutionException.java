package eu.algites.lib.data.smartdataobject;

/** An unexpected exception occurred during merge preparation or validation, before commit. */
public final class AIxSdoMergeExecutionException extends AIxSdoMergeConflictException {
    public AIxSdoMergeExecutionException(String aPath, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
    }
}
