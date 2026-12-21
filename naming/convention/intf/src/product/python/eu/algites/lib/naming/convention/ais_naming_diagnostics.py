"""Shared diagnostics; loading failures must never hide the original error."""
from functools import lru_cache
import logging
from threading import local

_LOGGER = logging.getLogger(__name__)
_STATE = local()
_PACKAGE = 'eu.algites.lib.naming.convention.diagnostic'
_DIST = 'eu-algites-pub-lib-general-naming-convention-intf'


@lru_cache(maxsize=2)
def _catalog(category):
    from eu.algites.lib.diagnostic.catalog.ais_diagnostic_catalog_loader import AIsDiagnosticCatalogLoader
    filename = 'catalog-fatal.yml' if category.endswith('-FTL') else 'catalog-error.yml'
    return AIsDiagnosticCatalogLoader.load_resource(_DIST, _PACKAGE, filename, category)


def information(code, **parameters):
    from eu.algites.lib.diagnostic.catalog.aicd_diagnostic_information import AIcdDiagnosticInformation
    values = {key: value if key in ('line', 'column') and type(value) is int
              else '<unknown>' if value is None else str(value)
              for key, value in parameters.items()}
    category = code.rsplit('-', 1)[0]
    if not getattr(_STATE, 'resolving', False):
        _STATE.resolving = True
        try:
            catalog = _catalog(category)
            if catalog.getDefinition(code) is not None:
                return catalog.create(code, values)
        except Exception:
            _LOGGER.warning('Cannot resolve naming diagnostic %s', code, exc_info=True)
        finally:
            _STATE.resolving = False
    return AIcdDiagnosticInformation(category, code, values,
                                     f'Naming diagnostic unavailable: {values}', None, None)


class AIcNamingException(ValueError):
    """Structured invalid naming input, compatible with the existing ValueError API."""
    def __init__(self, diagnostic):
        self.diagnostic = diagnostic
        message = f'[{diagnostic.definitionId}] {diagnostic.message}'
        if diagnostic.hint:
            message += '\nHint: ' + diagnostic.hint
        super().__init__(message)

    def __str__(self):
        return self.args[0]


class AIcNamingLookupException(AIcNamingException, KeyError):
    """Preserve callers explicitly catching lookup failures."""


class AIcNamingResourceException(AIcNamingException, FileNotFoundError):
    """Preserve callers explicitly catching missing resources."""


class AIcNamingReadException(AIcNamingException, OSError):
    """Existing I/O error boundary."""


class AIcNamingUnsupportedException(AIcNamingException, NotImplementedError):
    """Existing optional-operation error boundary."""


class AIcNamingFatalException(RuntimeError):
    def __init__(self, diagnostic):
        self.diagnostic = diagnostic
        super().__init__(str(AIcNamingException(diagnostic)))


def error(code, **parameters):
    return AIcNamingException(information(code, **parameters))


def lookup(code, **parameters):
    return AIcNamingLookupException(information(code, **parameters))


def missing_resource(code, **parameters):
    return AIcNamingResourceException(information(code, **parameters))


def io(code, **parameters):
    return AIcNamingReadException(information(code, **parameters))


def unsupported(code, **parameters):
    return AIcNamingUnsupportedException(information(code, **parameters))


def fatal(code, **parameters):
    return AIcNamingFatalException(information(code, **parameters))
