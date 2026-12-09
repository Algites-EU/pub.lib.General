package eu.algites.lib.common.set;

import eu.algites.lib.common.list.*;
import eu.algites.lib.common.validation.AIiValidatable;
import java.util.Set;
import java.util.function.Consumer;

/** A set with insertion-order iteration and optional cardinality bounds.
 * Stored elements must not mutate in a way that changes their equality.
 */
public interface AIiBoundedSet<T> extends Set<T>, AIiValidatable<AIcdBoundedListValidationIssue> {
    default boolean isReadOnly() { return false; }
    Integer getMinSize();
    Integer getMaxSize();
    AInBoundsMutationPolicy getMutationPolicy();
    void modifyAtomically(Consumer<Set<T>> aChange);
}
