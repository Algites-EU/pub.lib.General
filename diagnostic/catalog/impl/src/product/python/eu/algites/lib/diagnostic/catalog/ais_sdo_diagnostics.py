import logging
from threading import local
from eu.algites.lib.factory.cpdiscovery.ais_category_provider_discovery import AIsCategoryProviderDiscovery
from eu.algites.lib.factory.cpdiscovery.aia_category_provider_factory_definition import AIaCategoryProviderFactoryDefinition
from .aii_diagnostic_catalog_provider_factory import AIiDiagnosticCatalogProviderFactory

_STATE = local()


def diagnostic_text(aId, aFormat, aLine, aColumn, aReason):
    locCategory = aId.rsplit('-', 1)[0]
    locFallback = f'[{aId}] *** catalog {locCategory} does not contain the diagnostic item definition for code {aId} ***'
    if getattr(_STATE, 'resolving', False):
        return locFallback
    _STATE.resolving = True
    try:
        locCatalog = AIsCategoryProviderDiscovery.get_instance(
            AIaCategoryProviderFactoryDefinition(AIiDiagnosticCatalogProviderFactory, locCategory, 'algites-default'),
            AIiDiagnosticCatalogProviderFactory, locCategory)
        locDiagnostic = locCatalog.create(aId, {'p1': aFormat, 'p2': aLine, 'p3': aColumn, 'p4': aReason})
        return f'[{aId}] {locDiagnostic.message}'
    except Exception:
        logging.getLogger(__name__).warning('Cannot resolve SDO diagnostic %s', aId, exc_info=True)
        return locFallback
    finally:
        _STATE.resolving = False
