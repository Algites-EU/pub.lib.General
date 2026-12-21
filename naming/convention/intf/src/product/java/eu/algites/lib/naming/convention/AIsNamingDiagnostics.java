package eu.algites.lib.naming.convention;

import eu.algites.lib.diagnostic.catalog.AIcdDiagnosticInformation;
import eu.algites.lib.diagnostic.catalog.AIiDiagnosticCatalog;
import eu.algites.lib.diagnostic.catalog.AIsDiagnosticCatalogLoader;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Resolve diagnostics lazily from the shared, profile-independent product resource. */
public final class AIsNamingDiagnostics {
    private AIsNamingDiagnostics() {}
    private static final String ROOT = "/eu/algites/lib/naming/convention/diagnostic/";
    private static final Map<String, AIiDiagnosticCatalog> CATALOGS = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> RESOLVING = new ThreadLocal<>();

    public static AIcdDiagnosticInformation information(String aId, Object... aPairs) {
        var locValues = new LinkedHashMap<String, Object>();
        for (int i = 0; i < aPairs.length; i += 2) {
            Object value = aPairs[i + 1];
            String key = (String) aPairs[i];
            locValues.put(key, value == null ? "<unknown>" :
                    (key.equals("line") || key.equals("column")) && value instanceof Integer
                        ? value : value instanceof java.util.Set<?> set
                            ? set.stream().map(String::valueOf).sorted().toList().toString()
                            : String.valueOf(value));
        }
        String locCategory = aId.substring(0, aId.lastIndexOf('-'));
        if (!Boolean.TRUE.equals(RESOLVING.get())) {
            RESOLVING.set(true);
            try {
                var locCatalog = CATALOGS.computeIfAbsent(locCategory, category ->
                    AIsDiagnosticCatalogLoader.load(AIsNamingDiagnostics.class.getResource(ROOT +
                        (category.endsWith("-FTL") ? "catalog-fatal.yml" : "catalog-error.yml")), category));
                if (locCatalog.getDefinition(aId) != null) return locCatalog.create(aId, locValues);
            } catch (RuntimeException | LinkageError aError) {
                System.getLogger(AIsNamingDiagnostics.class.getName()).log(System.Logger.Level.WARNING,
                        "Cannot resolve naming diagnostic " + aId, aError);
            } finally { RESOLVING.remove(); }
        }
        // Never replace the original naming failure with a secondary catalog failure.
        return new AIcdDiagnosticInformation(locCategory, aId, locValues,
            "Naming diagnostic unavailable: " + locValues, null, null);
    }

    public static String text(AIcdDiagnosticInformation aInformation) {
        return "[" + aInformation.definitionId() + "] " + aInformation.message()
            + (aInformation.hint() == null ? "" : "\nHint: " + aInformation.hint());
    }

    public static AIcNamingException error(String aId, Object... aPairs) {
        return errorCaused(aId, null, aPairs);
    }
    public static AIcNamingException errorCaused(String aId, Throwable aCause, Object... aPairs) {
        return new AIcNamingException(information(aId, aPairs), aCause);
    }
    public static IOException io(String aId, Throwable aCause, Object... aPairs) {
        var locError = errorCaused(aId, aCause, aPairs);
        return new IOException(locError.getMessage(), locError);
    }
    public static UnsupportedOperationException unsupported(String aId, Object... aPairs) {
        var locError = error(aId, aPairs);
        return new UnsupportedOperationException(locError.getMessage(), locError);
    }
    public static IllegalStateException fatal(String aId, Object... aPairs) {
        var locError = error(aId, aPairs);
        return new IllegalStateException(locError.getMessage(), locError);
    }
}
