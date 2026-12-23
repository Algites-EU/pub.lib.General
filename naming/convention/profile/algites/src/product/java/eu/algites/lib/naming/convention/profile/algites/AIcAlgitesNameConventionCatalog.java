package eu.algites.lib.naming.convention.profile.algites;

import eu.algites.lib.naming.convention.impl.standard.AIcAbstractStandardNameConventionCatalog;
import java.net.URL;
import java.util.List;
import java.util.Objects;

/** Standard Algites naming catalog for one source technology. */
public final class AIcAlgitesNameConventionCatalog extends AIcAbstractStandardNameConventionCatalog {
    private final String category;

    public AIcAlgitesNameConventionCatalog(String aCategory) {
        category = aCategory;
    }

    @Override
    protected List<URL> getCatalogSourceUrls() {
        return List.of(Objects.requireNonNull(getClass().getResource(
                "/eu/algites/lib/naming/convention/sourcecode/algites-" + category + "-name-conventions.yml")));
    }
}
