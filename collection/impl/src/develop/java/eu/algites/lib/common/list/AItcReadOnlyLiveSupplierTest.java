package eu.algites.lib.common.list;


import org.testng.annotations.Test;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Exercises a field-like read-only wrapper whose underlying writable collection
 * is not initially materialized and can be replaced after the wrapper is made.
 * The regression is discovered and executed by TestNG during the Gradle test task.
 */
public final class AItcReadOnlyLiveSupplierTest {

    /**
     * Checks read-only behavior, live replacement and re-resolved indexed views.
     */
    @Test
    public void testRegression() {
        AtomicReference<AIiBoundedList<String>> list = new AtomicReference<>(new AIcBoundedList<>());
        AIcReadOnlyBoundedList<String> view = new AIcReadOnlyBoundedList<>(list::get);
        if (view.size() != 0 || !view.isReadOnly()) throw new AssertionError("Missing virtual list");
        AIcBoundedList<String> attached = new AIcBoundedList<>();
        attached.add("new");
        list.set(attached);
        if (!view.equals(List.of("new"))) throw new AssertionError("Read-only view became stale");
        try { view.add("x"); throw new AssertionError("Read-only write succeeded"); }
        catch (UnsupportedOperationException expected) { /* Mutation prohibited. */ }

        AIiKeyDefinition<String, String> definition = new AIiKeyDefinition<>() {
            /** {@inheritDoc} */
            @Override public String getId() { return "key"; }
            /** {@inheritDoc} */
            @Override public String extractKey(String item) { return item; }
            /** {@inheritDoc} */
            @Override public boolean isUnique() { return true; }
        };
        AtomicReference<AIiMultiMappedList<String>> indexed = new AtomicReference<>(
                new AIcMultiMappedList<>(false, List.of(definition)));
        AIcReadOnlyMultiMappedList<String> indexedView = new AIcReadOnlyMultiMappedList<>(indexed::get);
        Map<String, List<String>> savedIndex = indexedView.mapByKeyType(definition);
        AIcMultiMappedList<String> next = new AIcMultiMappedList<>(false, List.of(definition));
        next.add("present");
        indexed.set(next);
        if (!savedIndex.get("present").equals(List.of("present")))
            throw new AssertionError("Saved indexed view became stale");
        try { savedIndex.clear(); throw new AssertionError("Read-only map accepted clear"); }
        catch (UnsupportedOperationException expected) { /* Mutation prohibited. */ }
        System.out.println("OK: field-backed read-only views remain live without mutating owners");
    }
}
