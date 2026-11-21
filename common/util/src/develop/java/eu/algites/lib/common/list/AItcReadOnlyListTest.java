package eu.algites.lib.common.list;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Regression tests for cardinality-preserving, live read-only wrappers. The
 * wrapper must block all modification paths while retaining visibility of
 * changes made through the original writable collection.
 */
public class AItcReadOnlyListTest {
    /** Verifies direct, iterator, sublist and atomic mutations are rejected. */
    @Test
    public void testBoundedListWrapper() {
        AIcBoundedList<String> source = new AIcBoundedList<>();
        source.add("one");
        AIcReadOnlyBoundedList<String> view = new AIcReadOnlyBoundedList<>(source);
        Assert.assertTrue(view.isReadOnly());
        Assert.assertFalse(source.isReadOnly());
        Assert.expectThrows(UnsupportedOperationException.class, () -> view.add("two"));
        Assert.expectThrows(UnsupportedOperationException.class, () -> view.clear());
        Assert.expectThrows(UnsupportedOperationException.class, () -> view.modifyAtomically(a -> {}));
        Iterator<String> iterator = view.iterator();
        iterator.next();
        Assert.expectThrows(UnsupportedOperationException.class, iterator::remove);
        Assert.expectThrows(UnsupportedOperationException.class, () -> view.subList(0, 1).clear());
        source.add("two");
        Assert.assertEquals(view, List.of("one", "two"));
    }

    /** Verifies every key-map view rejects deletion and retains live values. */
    @Test
    public void testMultiMappedReadOnlyKeyMap() {
        AIiKeyDefinition<String, String> definition = new AIiKeyDefinition<>() {
            /** {@inheritDoc} */
            @Override public String getId() { return "identity"; }
            /** {@inheritDoc} */
            @Override public String extractKey(String value) { return value; }
            /** {@inheritDoc} */
            @Override public boolean isUnique() { return true; }
        };
        AIcMultiMappedList<String> source = new AIcMultiMappedList<>(false, List.of(definition));
        source.add("one");
        AIcReadOnlyMultiMappedList<String> view = new AIcReadOnlyMultiMappedList<>(source);
        Map<String, List<String>> keys = view.mapByKeyType(definition);
        Assert.assertEquals(keys.get("one"), List.of("one"));
        Assert.expectThrows(UnsupportedOperationException.class, () -> keys.remove("one"));
        Assert.expectThrows(UnsupportedOperationException.class, () -> keys.get("one").clear());
        Assert.expectThrows(UnsupportedOperationException.class, () -> keys.entrySet().iterator().next().setValue(List.of()));
        Assert.expectThrows(UnsupportedOperationException.class, () -> view.clearKeyDefinitions());
        source.add("two");
        Assert.assertEquals(keys.get("two"), List.of("two"));
        Assert.assertEquals(view.copyRange(0, 1).isReadOnly(), true);
    }
}
