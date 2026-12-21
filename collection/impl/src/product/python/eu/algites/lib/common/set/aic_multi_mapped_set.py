from __future__ import annotations
from collections.abc import MutableMapping
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from .aic_bounded_set import AIcBoundedSet
from .aii_multi_mapped_set import AIiMultiMappedSet, K
from ..list.aii_key_definition import AIiKeyDefinition
from typing import TypeVar

T = TypeVar("T")

class AIcMultiMappedSet(AIcBoundedSet[T], AIiMultiMappedSet[T]):
    """Set facade over the transactional multi-mapped list."""
    def __init__(self, definitions=None, values=(), **kwargs):
        unique = []
        for value in values:
            if value not in unique: unique.append(value)
        self._delegate = AIcMultiMappedList(definitions, unique, **kwargs)
        self._initialize_listeners()
    def getKeyDefinitions(self): return tuple(self._delegate._definitions)
    def map_by_key_type(self, definition: AIiKeyDefinition[T, K]) -> MutableMapping[K, tuple[T, ...]]: return self._delegate.map_by_key_type(definition)
    def key_definition(self, identifier: str) -> AIiKeyDefinition[T, object] | None: return self._delegate.key_definition(identifier)
    def get_key_count(self) -> int: return self._delegate.get_key_count()
    def is_dynamic_key_defs_set(self) -> bool: return self._delegate.is_dynamic_key_defs_list()
    def get_one_key_map(self) -> MutableMapping[object, tuple[T, ...]]: return self._delegate.get_one_key_map()
    def add_key_definition(self, definition: AIiKeyDefinition[T, object]) -> None: self._delegate.add_key_definition(definition)
    def remove_key_definition(self, identifier: str) -> bool: return self._delegate.remove_key_definition(identifier)
    def clear_key_definitions(self) -> None: self._delegate.clear_key_definitions()
    def invalidateIndexes(self): self._delegate.invalidateIndexes()
