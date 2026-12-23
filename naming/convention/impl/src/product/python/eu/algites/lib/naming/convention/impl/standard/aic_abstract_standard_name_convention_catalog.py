"""Standard naming catalog for provider-owned source URLs."""
from abc import abstractmethod
from .aic_name_convention_catalog import AIcNameConventionCatalog


class AIcAbstractStandardNameConventionCatalog(AIcNameConventionCatalog, abstract=True):
    """Load the concrete catalog's sources after construction, before publication."""

    def __init__(self):
        super().__init__({})
        self._initialized = False

    @abstractmethod
    def get_catalog_source_urls(self) -> list[str]:
        """Return absolute source URLs in catalog lookup order."""

    def initialize_catalog(self) -> None:
        """Resolve sources once; the factory calls this before returning the catalog."""
        self._initialize_catalog(False)

    def _initialize_catalog(self, defer_resolution: bool) -> None:
        if self._initialized:
            raise RuntimeError('Naming catalog already initialized')
        catalog = AIcNameConventionCatalog.load_urls(self.get_catalog_source_urls(), _defer_resolution=defer_resolution)
        super().__init__(catalog._config, catalog_source=catalog._catalog_source, _defer_resolution=defer_resolution)
        self._initialized = True
