package eu.algites.lib.data.smartdataobject.impl.common;


import org.testng.annotations.Test;
import eu.algites.lib.common.list.AIcBoundedList;
import eu.algites.lib.common.list.AIiBoundedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Standalone regression for first-write attachment and field-bound collection
 * reads. It can be executed without TestNG as a narrow bootstrap preflight.
 */
public final class AItcSdoLazyBoundedListSmokeTest {

    /**
     * Verifies that no-op and failed writes leave an unset field absent, while
     * a successful insertion attaches storage and existing views remain live.
     *
     */
    @Test
    public void testRegression() {
        AtomicReference<AIiBoundedList<String>> field = new AtomicReference<>();
        AIiBoundedList<String> prototype = new AIcBoundedList<>(null, 1);
        AIcSdoLazyBoundedList<String> view = new AIcSdoLazyBoundedList<>(
                () -> field.get() == null ? prototype : field.get(),
                () -> new AIcBoundedList<>(null, 1),
                candidate -> field.set(candidate),
                () -> field.get() != null);
        require(view.isEmpty(), "Unset field must be readable as empty");
        view.clear();
        view.addAll(List.of());
        require(field.get() == null, "No-op writes must not attach a field");
        try {
            view.modifyAtomically(values -> {
                values.add("ignored");
                throw new IllegalArgumentException("test failure");
            });
            throw new AssertionError("Failed transaction was accepted");
        } catch (IllegalArgumentException expected) {
            require(field.get() == null, "Failed callback attached a field");
        }
        view.add("first");
        require(field.get() != null, "Successful insertion must attach storage");
        require(view.equals(List.of("first")), "View lost the committed element");
        try {
            view.add("excess");
            throw new AssertionError("Cardinality excess was accepted");
        } catch (IllegalStateException expected) {
            require(view.equals(List.of("first")), "Failed cardinality check changed storage");
        }
        AIcBoundedList<String> replacement = new AIcBoundedList<>(null, 1);
        replacement.add("replacement");
        field.set(replacement);
        require(view.equals(List.of("replacement")), "Old view did not follow replacement");
        field.set(null);
        require(view.isEmpty(), "Old view did not follow unsetting");
    }

    /**
     * Fails an assertion with an actionable diagnostic.
     * @param aCondition condition that must hold
     * @param aMessage failure explanation
     */
    private static void require(boolean aCondition, String aMessage) {
        if (!aCondition) throw new AssertionError(aMessage);
    }
}
