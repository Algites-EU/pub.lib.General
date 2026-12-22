package eu.algites.lib.data.smartdataobject;

/** One target node has different incoming nodes in the same graph merge. */
public final class AIxSdoMergeSharedTargetConflictException extends AIxSdoMergeConflictException {
    public AIxSdoMergeSharedTargetConflictException(String aPath, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
    }
}
