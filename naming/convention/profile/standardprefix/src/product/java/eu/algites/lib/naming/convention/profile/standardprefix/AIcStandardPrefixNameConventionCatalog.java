package eu.algites.lib.naming.convention.profile.standardprefix;

import eu.algites.lib.naming.convention.impl.standard.AIcAbstractStandardNameConventionCatalog;
import java.net.URL;
import java.util.List;
import java.util.Objects;

/** Standard StandardPrefix naming catalog for one source technology. */
public final class AIcStandardPrefixNameConventionCatalog extends AIcAbstractStandardNameConventionCatalog {
    private final String category;

    public AIcStandardPrefixNameConventionCatalog(String aCategory) {
        category = aCategory;
    }

    @Override
    protected List<URL> getCatalogSourceUrls() {
        return List.of(Objects.requireNonNull(getClass().getResource(
                "/eu/algites/lib/naming/convention/sourcecode/standard-prefix-" + category + "-name-conventions.yml")));
    }
}
