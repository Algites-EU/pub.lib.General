package eu.algites.lib.data.smartdataobject.impl.common;

import eu.algites.lib.common.list.*;
import eu.algites.lib.common.set.*;
import java.util.*;
import java.util.function.*;

/** Live field-bound set view. Only effective writes attach absent storage. */
class AIcSdoSetView<T> extends AbstractSet<T> implements AIiBoundedSet<T> {
    private final Supplier<AIiBoundedSet<T>> source;
    private final Supplier<AIiBoundedSet<T>> factory;
    private final Consumer<AIiBoundedSet<T>> attach;
    private final Supplier<Boolean> present;
    private final boolean readOnly;
    private final Function<T,T> project;
    AIcSdoSetView(Supplier<AIiBoundedSet<T>> aSource, Supplier<AIiBoundedSet<T>> aFactory,
                  Consumer<AIiBoundedSet<T>> aAttach, Supplier<Boolean> aPresent,
                  boolean aReadOnly, Function<T,T> aProject) {
        source = aSource; factory = aFactory; attach = aAttach; present = aPresent;
        readOnly = aReadOnly; project = aProject;
    }
    final AIiBoundedSet<T> current() { return source.get(); }
    final T project(T aValue) { return project.apply(aValue); }
    final void requireWritable() { if (readOnly) throw new UnsupportedOperationException("Read-only set"); }
    final <R> R mutate(Function<AIiBoundedSet<T>,R> aChange, boolean aAttachEmpty) {
        requireWritable();
        if (present.get()) return aChange.apply(current());
        var locCandidate = factory.get();
        R locResult = aChange.apply(locCandidate);
        if (aAttachEmpty || !locCandidate.equals(current())) attach.accept(locCandidate);
        return locResult;
    }
    @Override public boolean isReadOnly() { return readOnly; }
    @Override public int size() { return current().size(); }
    @Override public Iterator<T> iterator() {
        Iterator<T> locIterator = current().iterator();
        return new Iterator<>() {
            public boolean hasNext() { return locIterator.hasNext(); }
            public T next() { return project(locIterator.next()); }
            public void remove() { requireWritable(); locIterator.remove(); }
        };
    }
    @Override public boolean add(T aValue) { return mutate(aSet -> aSet.add(aValue), false); }
    @Override public boolean addAll(Collection<? extends T> aValues) { return mutate(aSet -> aSet.addAll(aValues), false); }
    @Override public boolean remove(Object aValue) { return mutate(aSet -> aSet.remove(aValue), false); }
    @Override public boolean removeAll(Collection<?> aValues) { return mutate(aSet -> aSet.removeAll(aValues), false); }
    @Override public boolean retainAll(Collection<?> aValues) { return mutate(aSet -> aSet.retainAll(aValues), false); }
    @Override public boolean removeIf(Predicate<? super T> aPredicate) { return mutate(aSet -> aSet.removeIf(aPredicate), false); }
    @Override public void clear() { mutate(aSet -> { aSet.clear(); return null; }, false); }
    @Override public Integer getMinSize() { return current().getMinSize(); }
    @Override public Integer getMaxSize() { return current().getMaxSize(); }
    @Override public AInBoundsMutationPolicy getMutationPolicy() { return current().getMutationPolicy(); }
    @Override public boolean isValid() { return current().isValid(); }
    @Override public List<? extends AIcdBoundedListValidationIssue> getValidationIssues() { return current().getValidationIssues(); }
    @Override public void modifyAtomically(Consumer<Set<T>> aChange) {
        mutate(aSet -> { aSet.modifyAtomically(aChange); return null; }, false);
    }
}
