package eu.algites.lib.naming.convention;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/** Typed CPDiscovery factory for naming catalogs and specialized resolution contexts. */
public interface AIiNameConventionCatalogProviderFactory<
        I extends AIiNameConventionCatalog,
        C extends AIiCategoryProviderResolutionContext>
        extends AIiCategoryProviderFactory<I, C> {
}
