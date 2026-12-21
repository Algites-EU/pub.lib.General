"""Read-only projection preserving indexed set lookups."""
from __future__ import annotations
from collections.abc import MutableMapping
from .aii_multi_mapped_set import AIiMultiMappedSet, K
from ..list.aii_key_definition import AIiKeyDefinition
from typing import TypeVar

T = TypeVar("T")
from .aic_read_only_bounded_set import AIcReadOnlyBoundedSet

class _ReadOnlyMap(MutableMapping):
    def __init__(self, source, project):
        self._source, self._project = source, project
    def __getitem__(self, key): return tuple(self._project(v) for v in self._source[key])
    def _reject(self, *args, **kwargs): raise TypeError("Read-only key map")
    __setitem__ = __delitem__ = clear = pop = popitem = setdefault = update = _reject
    def __iter__(self): return iter(self._source)
    def __len__(self): return len(self._source)

class AIcReadOnlyMultiMappedSet(AIcReadOnlyBoundedSet[T], AIiMultiMappedSet[T]):
    def __init__(self, source, project=lambda value: value):
        super().__init__(source, project)
        self._maps = {}
    def key_definition(self, identifier: str) -> AIiKeyDefinition[T, object] | None: return self._source.key_definition(identifier)
    def get_key_count(self) -> int: return self._source.get_key_count()
    def is_dynamic_key_defs_set(self) -> bool: return False
    def map_by_key_type(self, definition: AIiKeyDefinition[T, K]) -> MutableMapping[K, tuple[T, ...]]:
        source = self._source.map_by_key_type(definition)
        if id(definition) not in self._maps:
            self._maps[id(definition)] = _ReadOnlyMap(source, self._project)
        return self._maps[id(definition)]
    def get_one_key_map(self) -> MutableMapping[object, tuple[T, ...]]:
        source = self._source.get_one_key_map()
        key = ("single", id(source))
        if key not in self._maps: self._maps[key] = _ReadOnlyMap(source, self._project)
        return self._maps[key]
    def add_key_definition(self, definition: AIiKeyDefinition[T, object]) -> None: self._reject()
    def remove_key_definition(self, identifier: str) -> bool: raise TypeError("Read-only bounded set")
    def clear_key_definitions(self) -> None: self._reject()
