package eu.algites.lib.common.object.cloning;

/**
 * Public, typed shallow-cloning contract, unlike the marker-only Java {@link Cloneable}.
 * A clone must have the exact runtime class of its source and independently owned
 * mutable instance state; references to its contained values remain shared.
 *
 * @param <T> declared return type of a clone
 */
public interface AIiCloneable<T> extends Cloneable {
    /**
     * Creates an independent object holding the same contained value references.
     * @return shallow copy with the same concrete runtime class as this object
     */
    T clone();
}
