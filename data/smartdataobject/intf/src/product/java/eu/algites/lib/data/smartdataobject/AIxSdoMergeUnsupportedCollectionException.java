package eu.algites.lib.data.smartdataobject;

/** The collection cannot support the selected graph merge. */
public final class AIxSdoMergeUnsupportedCollectionException extends AIxSdoMergeConflictException {
    public AIxSdoMergeUnsupportedCollectionException(String aPath, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
    }
}
