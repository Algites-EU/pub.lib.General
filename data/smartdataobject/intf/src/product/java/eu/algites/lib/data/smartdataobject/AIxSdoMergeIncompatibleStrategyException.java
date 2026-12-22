package eu.algites.lib.data.smartdataobject;

/** The selected strategy cannot be applied to the supplied values. */
public final class AIxSdoMergeIncompatibleStrategyException extends AIxSdoMergeConflictException {
    public AIxSdoMergeIncompatibleStrategyException(String aPath, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
    }
}
