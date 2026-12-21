"""Inputs for a CPDiscovery field-default invocation."""
from typing import Any
from eu.algites.lib.factory.cpdiscovery.aii_category_provider_resolution_context import AIiCategoryProviderResolutionContext

class AIiFieldDefaultValueFactoryContext(AIiCategoryProviderResolutionContext, abstract=True):
    def getExpectedType(self) -> Any: raise NotImplementedError
    def getDefaultArguments(self) -> tuple[str, ...]: raise NotImplementedError
