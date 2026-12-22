package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.common.object.change.AIxChangeRejectedException;

/** A staged merge could not produce a valid result. No merge writes have been committed. */
public abstract class AIxSdoMergeConflictException extends AIxChangeRejectedException {
    private final String path;
    protected AIxSdoMergeConflictException(String aPath, String aMessage, Throwable aCause) {
        super("SDO merge conflict at " + aPath + ": " + aMessage, aCause);
        path = aPath;
    }
    public String getPath() { return path; }
}
