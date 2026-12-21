"""Specialized CPDiscovery SPI for field default resolvers."""
from .aii_field_default_value_resolver import AIiFieldDefaultValueResolver
from .aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_factory import AIiCategoryProviderFactory

class AIiFieldDefaultValueResolverFactory(AIiCategoryProviderFactory[AIiFieldDefaultValueResolver, AIiFieldDefaultValueFactoryContext], abstract=True):
    """Factory category for constructing default value resolvers."""
