package eu.algites.lib.diagnostic.catalog;
import java.util.Map;
import java.util.List;
/** Validated catalog snapshot and diagnostic factory. */
public interface AIiDiagnosticCatalog {
    /** Find a read-only definition by exact ID, or null if not found. */
    AIigDiagnosticInformationDefinition_1 getDefinition(String aDefinitionId);
    /** All read-only definitions in catalog declaration order. */
    List<AIigDiagnosticInformationDefinition_1> getDefinitions();
    AIcdDiagnosticInformation create(String aDefinitionId, Map<String, ?> aParameters);
}
