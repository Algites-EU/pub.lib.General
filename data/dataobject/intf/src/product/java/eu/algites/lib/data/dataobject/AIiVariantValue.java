package eu.algites.lib.data.dataobject;

import eu.algites.lib.common.scalar.AIiVariantScalar;
import java.util.List;
import java.util.Objects;

/** Transparent recursive choice. Containers are immutable; objects may be mutable. */
public sealed interface AIiVariantValue {
    record ScalarValue(AIiVariantScalar value) implements AIiVariantValue {
        public ScalarValue { Objects.requireNonNull(value); }
    }
    record ObjectValue(AIiVariantDataObject value) implements AIiVariantValue {
        public ObjectValue { Objects.requireNonNull(value); }
    }
    record ListValue(List<AIiVariantValue> value) implements AIiVariantValue {
        public ListValue { value = List.copyOf(value); }
    }
}
