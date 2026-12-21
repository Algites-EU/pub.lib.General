package eu.algites.lib.naming.convention;

import java.util.Objects;

/** One immutable string value. */
public record AIcdSingleNameComponentValue(String value) implements AIiNameComponentValue {
    public AIcdSingleNameComponentValue {
        Objects.requireNonNull(value, "value");
    }

    public String getValue() { return value; }
}
