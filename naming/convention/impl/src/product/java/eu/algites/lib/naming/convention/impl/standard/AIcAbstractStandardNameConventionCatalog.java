package eu.algites.lib.naming.convention.impl.standard;

import java.io.IOException;
import java.net.URL;
import java.util.List;

/** Standard provider catalog backed by an ordered collection of source URLs. */
public abstract class AIcAbstractStandardNameConventionCatalog extends AIcNameConventionCatalog {
    private boolean initialized;

    /** Returns the sources owned by the concrete catalog. */
    protected abstract List<URL> getCatalogSourceUrls();

    /**
     * Loads and resolves the sources after construction and before publication.
     * The factory must call this method before returning the catalog.
     * @throws IOException if a catalog source cannot be read
     * @throws IllegalStateException if the catalog was already initialized
     */
    public final void initializeCatalog() throws IOException {
        initializeCatalog(true);
    }

    protected final void initializeCatalog(boolean aResolve) throws IOException {
        if (initialized) throw new IllegalStateException("Naming catalog already initialized");
        installCatalog(loadUrls(getCatalogSourceUrls(), aResolve));
        initialized = true;
    }
}
