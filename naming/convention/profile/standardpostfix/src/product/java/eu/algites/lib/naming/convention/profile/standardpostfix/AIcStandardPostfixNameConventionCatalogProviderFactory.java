package eu.algites.lib.naming.convention.profile.standardpostfix;

import eu.algites.lib.factory.cpdiscovery.*;
import eu.algites.lib.naming.convention.AIiNameConventionCatalog;
import eu.algites.lib.naming.convention.AIiNameConventionCatalogProviderFactory;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

/** Discovers and shares initialized, context-independent naming catalogs. */
@AIaCategoryProviderFactory(providerId = "standardpostfix", categories = {"java", "python", "xmldefs", "jsondefs", "yamldefs"})
public final class AIcStandardPostfixNameConventionCatalogProviderFactory implements AIiNameConventionCatalogProviderFactory<AIiNameConventionCatalog, AIiCategoryProviderResolutionContext> {
    private final Map<String, AIiNameConventionCatalog> catalogs = new HashMap<>();

    public Class<AIiNameConventionCatalog> getImplementationInterfaceType() { return AIiNameConventionCatalog.class; }
    public Class<AIiCategoryProviderResolutionContext> getContextInterfaceType() { return AIiCategoryProviderResolutionContext.class; }

    public synchronized AIiNameConventionCatalog createInstance(String aCategory, AIiCategoryProviderResolutionContext aContext) {
        if (!Set.of("java", "python", "xmldefs", "jsondefs", "yamldefs").contains(aCategory))
            throw new IllegalArgumentException(aCategory);
        return catalogs.computeIfAbsent(aCategory, locCategory -> {
            String locTechnology = locCategory.endsWith("defs") ? locCategory.substring(0, locCategory.length() - 1) : locCategory;
            var locCatalog = new AIcStandardPostfixNameConventionCatalog(locTechnology);
            try { locCatalog.initializeCatalog(); }
            catch (IOException locException) { throw new UncheckedIOException(locException); }
            return locCatalog;
        });
    }
}
