package eu.algites.lib.data.smartdataobject.impl.common;


import org.testng.annotations.Test;
import eu.algites.lib.common.list.AIcKeyDefinition;
import eu.algites.lib.common.list.AIcMultiMappedList;
import eu.algites.lib.common.list.AIiMultiMappedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Independent Java regression for indexed-list lazy attachment and live map
 * identity; executable through the Gradle TestNG test task in limited bootstrap runtimes.
 */
public final class AItcSdoLazyMultiMappedListSmokeTest {

    /**
     * Validates absent-field reads, first writes, index failures, map changes,
     * replacement of the field and definition registration.
     */
    @Test
    public void testRegression() {
        AIcKeyDefinition<String, String> key = new AIcKeyDefinition<>(
                "by-name", value -> value, true);
        AtomicReference<AIiMultiMappedList<String>> field = new AtomicReference<>();
        AIiMultiMappedList<String> prototype = fixed(key);
        AIcSdoLazyMultiMappedList<String> view = new AIcSdoLazyMultiMappedList<>(
                () -> field.get() == null ? prototype : field.get(),
                () -> fixed(key), field::set, () -> field.get() != null);
        Map<String, List<String>> index = view.mapByKeyType(key);
        require(index == view.mapByKeyType(key), "Index map lost its stable identity");
        require(view.isEmpty() && index.isEmpty(), "Absent field should read as empty");
        view.clear();
        view.addAll(List.of());
        require(field.get() == null, "Empty changes materialized the indexed field");
        try {
            view.modifyAtomically(values -> {
                values.add("uncommitted");
                throw new IllegalArgumentException("test failure");
            });
            throw new AssertionError("A failed edit was accepted");
        } catch (IllegalArgumentException expected) {
            require(field.get() == null, "A failed edit attached indexed storage");
        }
        view.add("first");
        require(field.get() != null, "First value was not attached");
        require(index.get("first").equals(List.of("first")), "Live map lost inserted value");
        try {
            view.add("first");
            throw new AssertionError("Duplicate key was accepted");
        } catch (IllegalArgumentException expected) {
            require(view.size() == 1, "Failed unique index validation changed the list");
        }
        AIiMultiMappedList<String> replacement = fixed(key);
        replacement.add("replacement");
        field.set(replacement);
        require(index.get("replacement").equals(List.of("replacement")),
                "Cached map did not follow field replacement");
        require(view.getOneKeyMap().get("replacement").equals(List.of("replacement")),
                "Sole-key map did not follow field replacement");
        index.remove("replacement");
        require(view.isEmpty(), "Key removal did not mutate the indexed field");
        field.set(null);
        require(view.isEmpty(), "A detached view did not observe field unsetting");

        AtomicReference<AIiMultiMappedList<String>> dynamic = new AtomicReference<>();
        AIiMultiMappedList<String> dynamicPrototype = new AIcMultiMappedList<>();
        AIcSdoLazyMultiMappedList<String> dynamicView = new AIcSdoLazyMultiMappedList<>(
                () -> dynamic.get() == null ? dynamicPrototype : dynamic.get(),
                AIcMultiMappedList::new, dynamic::set, () -> dynamic.get() != null);
        dynamicView.removeKeyDefinition("unknown");
        require(dynamic.get() == null, "No-op key-definition removal attached a field");
        dynamicView.addKeyDefinition(key);
        require(dynamic.get() != null && dynamicView.getKeyCount() == 1,
                "Successful key registration did not attach indexed storage");
        System.out.println("PASS Java field-bound lazy MultiMappedList and index maps");
    }

    /**
     * Creates a fresh fixed single-key indexed list that shares the declared
     * immutable key definition identity with other lists in this test.
     * @param aKey schema-like stable definition used to index elements
     * @return new empty indexed list
     */
    private static AIiMultiMappedList<String> fixed(AIcKeyDefinition<String, String> aKey) {
        return new AIcMultiMappedList<>(false, List.of(aKey));
    }

    /**
     * Fails a contract assertion with an actionable message.
     * @param aCondition expected assertion condition
     * @param aMessage failure explanation
     */
    private static void require(boolean aCondition, String aMessage) {
        if (!aCondition) throw new AssertionError(aMessage);
    }
}
