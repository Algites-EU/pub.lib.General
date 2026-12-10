package eu.algites.lib.diagnostic.catalog;
import java.util.Map;
/** Immutable occurrence with original scalar values and rendered texts. */
public record AIcdDiagnosticInformation(String catalogId, String definitionId, Map<String, Object> parameters,
                              String message, String hint, String documentationUrl) {
    public AIcdDiagnosticInformation { parameters = Map.copyOf(parameters); }
}
