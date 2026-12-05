package eu.algites.lib.data.smartdataobject.impl.common;

import java.util.Objects;

/**
 * Base of generated nested read-only SDO proxies. The instance owns exactly
 * one non-null reference to its underlying writable SDO; the generated owning
 * SDO caches and exposes one proxy through getReadOnlyProxy().
 *
 * <p>A proxy is a live read-only view rather than an immutable snapshot. Its
 * constructor must not call getters or publish a partially constructed SDO.
 * Generated concrete proxies are final and only expose the read-only contract.</p>
 *
 * @param <PO> concrete writable SDO implementation being represented
 */
public abstract class AIcSmartDataObjectProxy<PO extends AIcSmartDataObject<?, ?>>
        implements eu.algites.lib.data.smartdataobject.AIiSdoValueSource {
    private final PO proxiedObject;

    /**
     * Retains the owning writable instance without inspecting its state.
     * @param aObject non-null mutable SDO instance
     * @throws NullPointerException if aObject is null
     */
    protected AIcSmartDataObjectProxy(PO aObject) {
        proxiedObject = Objects.requireNonNull(aObject, "aObject");
    }

    /**
     * Returns the mutable delegate for generated subclass implementations only.
     * This method must never be published through the read-only interface.
     *
     * @return underlying writable SDO instance
     */
    protected final PO getProxiedObject() { return proxiedObject; }


    /** Internal package-only backing accessor; not part of public read-only contracts. */
    final PO sdoBackingObject() { return proxiedObject; }

    /**
     * Compares this read-only view as the underlying SDO raw object graph.
     * @param aOther other SDO or its read-only proxy
     * @return true if their underlying graphs are equivalent
     */
    @Override public final boolean equals(Object aOther) {
        return AIsSmartDataObjectGraphValues.equivalent(proxiedObject, aOther);
    }

    /**
     * Returns the same mutable graph hash as the underlying SDO.
     * @return underlying SDO content hash
     */
    @Override public final int hashCode() { return proxiedObject.hashCode(); }

    /**
     * Reads and recursively adapts a field's effective value. Unlike regular
     * collection getters, it never materializes a missing field; generator
     * must supply a special virtual-list view for declared list fields.
     *
     * @param aField semantic identifier of a schema-declared data field
     * @return scalar value or read-only view; null when absent
     */
    protected final Object getReadOnlyEffectiveField(String aField) {
        return AIcSmartDataObject.readOnlyValue(proxiedObject.get_EffectiveField(aField));
    }

    /**
     * Returns a read-only collection view without marking an unset field as
     * present. Existing writable collections are wrapped, never returned.
     *
     * @param aField semantic identifier of the list field
     * @param aMapped true for an indexed/multimapped list
     * @return read-only collection, or null for explicitly null fields
     */
    protected final Object getReadOnlyCollectionField(String aField, boolean aMapped) {
        return proxiedObject.get_ReadOnlyCollectionField(aField, aMapped);
    }

    /**
     * Returns the raw field value through the same non-mutating adaptation.
     * @param aField semantic identifier of a schema-declared field
     * @return raw value projected to read-only form; null when absent
     */
    protected final Object getReadOnlyRawField(String aField) {
        return AIcSmartDataObject.readOnlyValue(proxiedObject.get_RawField(aField));
    }

    /**
     * Reports raw field presence without loading a default value.
     * @param aField schema-declared semantic field identifier
     * @return whether a raw assignment exists
     */
    protected final boolean isReadOnlyFieldPresent(String aField) {
        return proxiedObject.isRawFieldPresent(aField);
    }

    /**
     * Reports whether the raw field holds the explicit EMPTY marker.
     * @param aField schema-declared semantic field identifier
     * @return true exactly for the raw EMPTY state
     */
    protected final boolean isReadOnlyFieldEmpty(String aField) {
        return proxiedObject.isEmpty_Field(aField);
    }
}
