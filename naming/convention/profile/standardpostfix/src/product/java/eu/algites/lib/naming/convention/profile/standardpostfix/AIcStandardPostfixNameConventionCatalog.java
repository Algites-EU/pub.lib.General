package eu.algites.lib.naming.convention.profile.standardpostfix;

import eu.algites.lib.naming.convention.impl.standard.AIcAbstractStandardNameConventionCatalog;
import java.net.URL;
import java.util.List;
import java.util.Objects;

/** Standard StandardPostfix naming catalog for one source technology. */
public final class AIcStandardPostfixNameConventionCatalog extends AIcAbstractStandardNameConventionCatalog {
    private final String category;

    public AIcStandardPostfixNameConventionCatalog(String aCategory) {
        category = aCategory;
    }

    @Override
    protected List<URL> getCatalogSourceUrls() {
        return List.of(Objects.requireNonNull(getClass().getResource(
                "/eu/algites/lib/naming/convention/sourcecode/standard-postfix-" + category + "-name-conventions.yml")));
    }
}
