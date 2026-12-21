package eu.algites.lib.diagnostic.catalog;

import java.util.Map;
import eu.algites.lib.factory.cpdiscovery.AIsCategoryProviderDiscovery;

/** Resolve SDO diagnostics without making parser failures depend on catalog availability. */
public final class AIsSdoDiagnostics {
    private AIsSdoDiagnostics() {}
    private static final ThreadLocal<Boolean> RESOLVING = new ThreadLocal<>();
    public static String text(String aId, String aFormat, int aLine, int aColumn, String aReason) {
        String locCategory = aId.substring(0, aId.lastIndexOf('-'));
        String locFallback = "[" + aId + "] *** catalog " + locCategory + " does not contain the diagnostic item definition for code " + aId + " ***";
        if (Boolean.TRUE.equals(RESOLVING.get())) return locFallback;
        RESOLVING.set(true);
        try {
            var locCatalog = AIsCategoryProviderDiscovery.getRegistry().getInstance(
                    AIiDiagnosticCatalogProviderFactory.class, locCategory, "algites-default", null);
            var locDiagnostic = locCatalog.create(aId, Map.of("p1", aFormat, "p2", aLine, "p3", aColumn, "p4", aReason));
            return "[" + aId + "] " + locDiagnostic.message();
        } catch (RuntimeException | java.util.ServiceConfigurationError aError) {
            System.getLogger(AIsSdoDiagnostics.class.getName()).log(System.Logger.Level.WARNING, "Cannot resolve SDO diagnostic " + aId, aError);
            return locFallback;
        } finally { RESOLVING.remove(); }
    }
}
