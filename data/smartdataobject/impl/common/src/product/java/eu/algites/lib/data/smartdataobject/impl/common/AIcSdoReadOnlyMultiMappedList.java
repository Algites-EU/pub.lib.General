package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.AIcReadOnlyMultiMappedList;
import eu.algites.lib.common.list.AIiMultiMappedList;
import java.util.AbstractList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * Live read-only indexed list whose element and map-value reads automatically
 * return the stable read-only proxies of embedded writable SmartDataObjects.
 * Index operations cannot alter the source; keys remain the declared keys
 * of the original list.
 *
 * @param <T> exposed read-interface type of the indexed values
 */
public final class AIcSdoReadOnlyMultiMappedList<T> extends AIcReadOnlyMultiMappedList<T> {
    /**
     * Wraps a mapped list while keeping its live index definitions.
     * @param aDelegate non-null writable indexed SDO list
     */
    public AIcSdoReadOnlyMultiMappedList(AIiMultiMappedList<T> aDelegate) { super(aDelegate); }

    /**
     * Resolves a mutable index dynamically so a formerly absent field may
     * become materialized without making the read-only view stale.
     * @param aSupplier side-effect-free source of the current indexed list
     */
    public AIcSdoReadOnlyMultiMappedList(Supplier<? extends AIiMultiMappedList<T>> aSupplier) {
        super(aSupplier);
    }

    /** {@inheritDoc} */
    @SuppressWarnings("unchecked")
    @Override public T get(int aIndex) {
        return (T) AIcSmartDataObject.readOnlyValue(super.get(aIndex));
    }

    /**
     * Creates a detached read-only indexed range whose elements retain SDO
     * read-only projection. The generic parent's copy would lose the element
     * adaptation and could expose writable SDO instances through get().
     *
     * @param aFrom inclusive position in the current source
     * @param aTo exclusive position in the current source
     * @return independently backed read-only SDO-aware indexed range
     * @throws IndexOutOfBoundsException if the range is invalid
     */
    @Override public AIiMultiMappedList<T> copyRange(int aFrom, int aTo) {
        return new AIcSdoReadOnlyMultiMappedList<>(currentSdoIndexed().copyRange(aFrom, aTo));
    }

    /**
     * Returns the present backing index without exposing it to callers.
     * The supplier remains live, including after a source-field replacement.
     *
     * @return current indexed list
     */
    @SuppressWarnings("unchecked")
    private AIiMultiMappedList<T> currentSdoIndexed() {
        return (AIiMultiMappedList<T>) currentDelegate();
    }

    /** {@inheritDoc} */
    @Override protected List<T> readonlyValues(List<T> aItems) {
        return Collections.unmodifiableList(new AbstractList<>() {
            @SuppressWarnings("unchecked")
            @Override public T get(int aIndex) {
                return (T) AIcSmartDataObject.readOnlyValue(aItems.get(aIndex));
            }
            @Override public int size() { return aItems.size(); }
        });
    }
}
