package eu.algites.lib.naming.convention.impl.standard;

import java.io.IOException;
import java.net.URL;
import java.util.List;

/** User-supplied definitions for application to a standard catalog. */
public final class AIcCustomNameConventionCatalog extends AIcAbstractStandardNameConventionCatalog {
    private final List<URL> sources;

    /**
     * Loads definitions from the supplied URLs. References to standard definitions
     * are resolved only when this catalog is applied to a base catalog.
     * @param aCatalogSourceUrls ordered source URLs
     * @throws IOException if a source cannot be read
     */
    public AIcCustomNameConventionCatalog(List<URL> aCatalogSourceUrls) throws IOException {
        sources = List.copyOf(aCatalogSourceUrls);
        initializeCatalog(false);
    }

    @Override
    protected List<URL> getCatalogSourceUrls() {
        return sources;
    }
}
