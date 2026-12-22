package eu.algites.lib.common.set;

/** A candidate set contains equal items. */
public final class AIxDuplicateSetItemException extends IllegalArgumentException {
    private final Object item;

    public AIxDuplicateSetItemException(Object aItem, String aMessage) {
        super(aMessage);
        item = aItem;
    }

    /** @return an item that duplicates another candidate member */
    public Object getItem() { return item; }
}
