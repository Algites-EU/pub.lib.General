package eu.algites.lib.common.set;

import eu.algites.lib.common.list.*;
import java.util.*;
import java.util.function.*;

/** Live read-only bounded set, optionally projecting its members. */
public class AIcReadOnlyBoundedSet<T> extends AbstractSet<T> implements AIiBoundedSet<T> {
    protected final AIiBoundedSet<T> source;
    protected final Function<T,T> project;
    public AIcReadOnlyBoundedSet(AIiBoundedSet<T> aSource) { this(aSource, Function.identity()); }
    public AIcReadOnlyBoundedSet(AIiBoundedSet<T> aSource, Function<T,T> aProject) {
        source = Objects.requireNonNull(aSource); project = Objects.requireNonNull(aProject);
    }
    @Override public boolean isReadOnly() { return true; }
    @Override public int size() { return source.size(); }
    @Override public Iterator<T> iterator() { return source.stream().map(project).iterator(); }
    @Override public Integer getMinSize() { return source.getMinSize(); }
    @Override public Integer getMaxSize() { return source.getMaxSize(); }
    @Override public AInBoundsMutationPolicy getMutationPolicy() { return source.getMutationPolicy(); }
    @Override public boolean isValid() { return source.isValid(); }
    @Override public List<? extends AIcdBoundedListValidationIssue> getValidationIssues() { return source.getValidationIssues(); }
    @Override public boolean add(T aValue) { throw new UnsupportedOperationException(); }
    @Override public boolean remove(Object aValue) { throw new UnsupportedOperationException(); }
    @Override public boolean addAll(Collection<? extends T> aValues) { throw new UnsupportedOperationException(); }
    @Override public boolean removeAll(Collection<?> aValues) { throw new UnsupportedOperationException(); }
    @Override public boolean retainAll(Collection<?> aValues) { throw new UnsupportedOperationException(); }
    @Override public boolean removeIf(Predicate<? super T> aPredicate) { throw new UnsupportedOperationException(); }
    @Override public void clear() { throw new UnsupportedOperationException(); }
    @Override public void modifyAtomically(Consumer<Set<T>> aChange) { throw new UnsupportedOperationException(); }
}
