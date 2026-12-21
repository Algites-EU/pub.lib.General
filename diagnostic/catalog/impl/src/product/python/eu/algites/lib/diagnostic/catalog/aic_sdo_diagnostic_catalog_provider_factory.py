from eu.algites.lib.factory.cpdiscovery.category_provider_factory import category_provider_factory
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext
from .aii_diagnostic_catalog_provider_factory import AIiDiagnosticCatalogProviderFactory
from .aii_diagnostic_catalog import AIiDiagnosticCatalog
from .ais_diagnostic_catalog_loader import AIsDiagnosticCatalogLoader


@category_provider_factory(provider_id='algites-default', categories=('ALG-SDO-ERR',))
class AIcSdoDiagnosticCatalogProviderFactory(AIiDiagnosticCatalogProviderFactory):
    def get_implementation_interface_type(self) -> type[AIiDiagnosticCatalog]:
        return AIiDiagnosticCatalog

    def get_context_interface_type(self) -> type[AIiCategoryProviderResolutionContext]:
        return AIiCategoryProviderResolutionContext

    def create_instance(self, category: str, context: AIiCategoryProviderResolutionContext) -> AIiDiagnosticCatalog:
        if category != 'ALG-SDO-ERR':
            raise ValueError(category)
        return AIsDiagnosticCatalogLoader.load_resource(
            'eu-algites-pub-lib-general-data-smartdataobject-impl-common',
            'eu.algites.lib.data.smartdataobject.impl.diagnostic', 'catalog-error.yml', category)
