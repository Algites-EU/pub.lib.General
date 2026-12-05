package eu.algites.lib.data.smartdataobject;

import eu.algites.lib.common.object.change.AIxChangeRejectedException;

/** A staged merge could not produce a valid result. No merge writes have been committed. */
public class AIxSdoMergeConflictException extends AIxChangeRejectedException {
    private final String path;
    public AIxSdoMergeConflictException(String path, String message, Throwable cause) {
        super("SDO merge conflict at " + path + ": " + message, cause);
        this.path = path;
    }
    public String getPath() { return path; }
}
