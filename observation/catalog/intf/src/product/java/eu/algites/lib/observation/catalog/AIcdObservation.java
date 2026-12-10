package eu.algites.lib.observation.catalog;
import java.util.Map;
/** Immutable occurrence with original scalar values and rendered texts. */
public record AIcdObservation(String catalogId, String itemId, Map<String, Object> parameters,
                              String message, String hint, String documentationUrl) {
    public AIcdObservation { parameters = Map.copyOf(parameters); }
}
