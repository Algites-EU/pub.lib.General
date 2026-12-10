package eu.algites.lib.observation.catalog;
import java.util.Map;
/** Validated catalog snapshot and observation factory. */
public interface AIiObservationCatalog {
    AIcdObservation create(String aItemId, Map<String, ?> aParameters);
}
