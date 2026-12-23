"""User-supplied naming definitions for application to a standard catalog."""
from collections.abc import Sequence
from .aic_abstract_standard_name_convention_catalog import AIcAbstractStandardNameConventionCatalog


class AIcCustomNameConventionCatalog(AIcAbstractStandardNameConventionCatalog):
    """Load source URLs, deferring reference resolution until catalog application."""

    def __init__(self, catalog_source_urls: Sequence[str]):
        super().__init__()
        self._sources = tuple(catalog_source_urls)
        self._initialize_catalog(True)

    def get_catalog_source_urls(self) -> list[str]:
        return list(self._sources)
