package eu.algites.lib.diagnostic.catalog;

import eu.algites.lib.factory.cpdiscovery.*;

@AIaCategoryProviderFactory(providerId = "algites-default", categories = {"ALG-SDO-ERR"})
public final class AIcSdoDiagnosticCatalogProviderFactory implements AIiDiagnosticCatalogProviderFactory {
    public Class<AIiDiagnosticCatalog> getImplementationInterfaceType() { return AIiDiagnosticCatalog.class; }
    public Class<AIiCategoryProviderResolutionContext> getContextInterfaceType() { return AIiCategoryProviderResolutionContext.class; }
    public AIiDiagnosticCatalog createInstance(String aCategory, AIiCategoryProviderResolutionContext aContext) {
        if (!"ALG-SDO-ERR".equals(aCategory)) throw new IllegalArgumentException(aCategory);
        return AIsDiagnosticCatalogLoader.load(getClass().getResource("/eu/algites/lib/data/smartdataobject/impl/diagnostic/catalog-error.yml"), aCategory);
    }
}
