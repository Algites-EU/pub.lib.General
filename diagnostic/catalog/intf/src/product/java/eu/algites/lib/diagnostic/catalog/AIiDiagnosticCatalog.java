package eu.algites.lib.diagnostic.catalog;
import java.util.Map;
/** Validated catalog snapshot and diagnostic factory. */
public interface AIiDiagnosticCatalog {
    AIcdDiagnosticInformation create(String aDefinitionId, Map<String, ?> aParameters);
}
