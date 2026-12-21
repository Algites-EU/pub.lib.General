"""Public, immutable-view contract for registered CPDiscovery factory metadata."""
from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta


class AIiCategoryProviderFactoryMetadata(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Read-only metadata attributes independent of the concrete representation.

    Implementations explicitly inherit this contract.
    """

    @property
    @abstractmethod
    def category(self) -> str: ...

    @property
    @abstractmethod
    def provider_id(self) -> str: ...

    @property
    @abstractmethod
    def implementation_interface_type(self) -> type: ...

    @property
    @abstractmethod
    def context_interface_type(self) -> type: ...

    @property
    @abstractmethod
    def default_provider(self) -> bool: ...

    @property
    @abstractmethod
    def source(self) -> str: ...
