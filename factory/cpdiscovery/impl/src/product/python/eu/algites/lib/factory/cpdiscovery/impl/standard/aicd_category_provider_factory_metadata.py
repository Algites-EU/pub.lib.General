"""Immutable registry metadata; inspection never creates a provider instance."""
from dataclasses import dataclass
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory_metadata import AIiCategoryProviderFactoryMetadata


@dataclass(frozen=True, slots=True)
class AIcdCategoryProviderFactoryMetadata(AIiCategoryProviderFactoryMetadata):
    """One specialized factory interface/category/provider registration."""
    category: str
    provider_id: str
    implementation_interface_type: type
    context_interface_type: type
    default_provider: bool
    source: str
