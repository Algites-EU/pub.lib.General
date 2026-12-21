"""Immutable field-default resolution context."""
from dataclasses import dataclass
from typing import Any
from .aii_field_default_value_factory_context import AIiFieldDefaultValueFactoryContext

@dataclass(frozen=True)
class AIcFieldDefaultValueFactoryContext(AIiFieldDefaultValueFactoryContext):
    expected_type: Any
    default_arguments: tuple[str, ...]

    def getExpectedType(self) -> Any: return self.expected_type
    def getDefaultArguments(self) -> tuple[str, ...]: return self.default_arguments
