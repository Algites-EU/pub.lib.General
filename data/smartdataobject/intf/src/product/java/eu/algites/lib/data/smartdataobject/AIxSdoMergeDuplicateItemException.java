package eu.algites.lib.data.smartdataobject;

/** The merge would produce duplicate set members. */
public final class AIxSdoMergeDuplicateItemException extends AIxSdoMergeConflictException {
    private final Object item;

    public AIxSdoMergeDuplicateItemException(String aPath, Object aItem, String aMessage, Throwable aCause) {
        super(aPath, aMessage, aCause);
        item = aItem;
    }

    /** @return an item that duplicates another candidate member */
    public Object getItem() { return item; }
}
