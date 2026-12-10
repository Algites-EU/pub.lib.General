package eu.algites.lib.diagnostic.catalog;

import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderFactory;
import eu.algites.lib.factory.cpdiscovery.AIiCategoryProviderResolutionContext;

/** Discovers a diagnostic catalog by provider and category, without severity policy. */
public interface AIiDiagnosticCatalogProviderFactory extends
        AIiCategoryProviderFactory<AIiDiagnosticCatalog, AIiCategoryProviderResolutionContext> {
}
