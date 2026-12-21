from __future__ import annotations
from abc import abstractmethod
from collections.abc import MutableMapping
from typing import TypeVar
from ..list.aii_key_definition import AIiKeyDefinition
from .aii_bounded_set import AIiBoundedSet

T = TypeVar("T", covariant=True)
K = TypeVar("K")

from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiMultiMappedSet(AIiBoundedSet[T], metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Ordered set with live deletion-only key maps."""
    @abstractmethod
    def map_by_key_type(self, definition: AIiKeyDefinition[T, K]) -> MutableMapping[K, tuple[T, ...]]: ...
    @abstractmethod
    def key_definition(self, identifier: str) -> AIiKeyDefinition[T, object] | None: ...
    @abstractmethod
    def get_key_count(self) -> int: ...
    def is_one_key_set(self) -> bool: return self.get_key_count() == 1
    @abstractmethod
    def is_dynamic_key_defs_set(self) -> bool: ...
    @abstractmethod
    def get_one_key_map(self) -> MutableMapping[object, tuple[T, ...]]: ...
    @abstractmethod
    def add_key_definition(self, definition: AIiKeyDefinition[T, object]) -> None: ...
    @abstractmethod
    def remove_key_definition(self, identifier: str) -> bool: ...
    @abstractmethod
    def clear_key_definitions(self) -> None: ...
    def map_by_key_id(self, identifier: str) -> MutableMapping[object, tuple[T, ...]]:
        definition = self.key_definition(identifier)
        if definition is None: raise ValueError("Unknown key definition: " + identifier)
        return self.map_by_key_type(definition)
