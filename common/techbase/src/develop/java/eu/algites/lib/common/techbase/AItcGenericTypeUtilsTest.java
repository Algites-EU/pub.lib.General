package eu.algites.lib.common.techbase;

import java.lang.reflect.*;
import java.util.List;
import org.testng.annotations.Test;
import static org.testng.Assert.*;

public class AItcGenericTypeUtilsTest {
    interface Base<T, U> { List<? extends T> getItems(); List<? super U> getSink(); T[] getArray(); }
    interface Reordered<A, B> extends Base<B, A> { }
    interface Fixed<T> extends Reordered<String, T> { }
    static abstract class Concrete implements Fixed<Integer> { }
    interface Expected { List<? extends Integer> getItems(); List<? super String> getSink(); }
    interface Recursive<T extends Comparable<T>> { }
    @Test public void resolvesHierarchy() throws Exception {
        for (String name : List.of("getItems", "getSink")) {
            Type expected = Expected.class.getMethod(name).getGenericReturnType();
            Type actual = AIsGenericTypeUtils.resolve(Base.class.getMethod(name).getGenericReturnType(), Base.class, Concrete.class);
            assertEquals(actual, expected);
            assertEquals(expected, actual);
            assertEquals(actual.hashCode(), expected.hashCode());
        }
        assertEquals(AIsGenericTypeUtils.resolve(Base.class.getMethod("getArray").getGenericReturnType(), Base.class, Concrete.class), Integer[].class);
    }
    @Test public void preservesUnboundVariablesAndTerminatesOnRecursiveBounds() {
        TypeVariable<?> v = Recursive.class.getTypeParameters()[0];
        assertEquals(AIsGenericTypeUtils.resolve(v, Recursive.class, Recursive.class), v);
        assertNull(AIsGenericTypeUtils.findClass(v, c -> c == String.class));
        assertEquals(AIsGenericTypeUtils.findClass(v, c -> c == Comparable.class), Comparable.class);
    }
}
