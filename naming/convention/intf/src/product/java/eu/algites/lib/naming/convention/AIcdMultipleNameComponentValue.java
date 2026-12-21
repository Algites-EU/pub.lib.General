package eu.algites.lib.naming.convention;

import java.util.List;

/** An immutable, ordered sequence of strings, including an empty or single-item sequence. */
public record AIcdMultipleNameComponentValue(List<String> values) implements AIiNameComponentValue {
    public AIcdMultipleNameComponentValue {
        values = List.copyOf(values);
    }

    public List<String> getValues() { return values; }
}
