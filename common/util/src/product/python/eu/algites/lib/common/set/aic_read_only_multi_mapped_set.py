"""Read-only projection preserving indexed set lookups."""
from collections.abc import Mapping
from .aii_multi_mapped_set import AIiMultiMappedSet, T
from .aic_read_only_bounded_set import AIcReadOnlyBoundedSet

class _ReadOnlyMap(Mapping):
    def __init__(self, source, project):
        self._source, self._project = source, project
    def __getitem__(self, key): return tuple(self._project(v) for v in self._source[key])
    def __iter__(self): return iter(self._source)
    def __len__(self): return len(self._source)

class AIcReadOnlyMultiMappedSet(AIcReadOnlyBoundedSet[T], AIiMultiMappedSet[T]):
    def __init__(self, source, project=lambda value: value):
        super().__init__(source, project)
        self._maps = {}
    def key_definition(self, identifier): return self._source.key_definition(identifier)
    def get_key_count(self): return self._source.get_key_count()
    def is_dynamic_key_defs_set(self): return False
    def map_by_key_type(self, definition):
        source = self._source.map_by_key_type(definition)
        if id(definition) not in self._maps:
            self._maps[id(definition)] = _ReadOnlyMap(source, self._project)
        return self._maps[id(definition)]
    def get_one_key_map(self):
        source = self._source.get_one_key_map()
        key = ("single", id(source))
        if key not in self._maps: self._maps[key] = _ReadOnlyMap(source, self._project)
        return self._maps[key]
    add_key_definition = remove_key_definition = clear_key_definitions = AIcReadOnlyBoundedSet._reject
