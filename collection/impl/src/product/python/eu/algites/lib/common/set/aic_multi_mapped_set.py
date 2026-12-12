from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from .aic_bounded_set import AIcBoundedSet
from .aii_multi_mapped_set import AIiMultiMappedSet, T

class AIcMultiMappedSet(AIcBoundedSet[T], AIiMultiMappedSet[T]):
    """Set facade over the transactional multi-mapped list."""
    def __init__(self, definitions=None, values=(), **kwargs):
        unique = []
        for value in values:
            if value not in unique: unique.append(value)
        self._delegate = AIcMultiMappedList(definitions, unique, **kwargs)
        self._initialize_listeners()
    def getKeyDefinitions(self): return tuple(self._delegate._definitions)
    def map_by_key_type(self, definition): return self._delegate.map_by_key_type(definition)
    def key_definition(self, identifier): return self._delegate.key_definition(identifier)
    def get_key_count(self): return self._delegate.get_key_count()
    def is_dynamic_key_defs_set(self): return self._delegate.is_dynamic_key_defs_list()
    def get_one_key_map(self): return self._delegate.get_one_key_map()
    def add_key_definition(self, definition): self._delegate.add_key_definition(definition)
    def remove_key_definition(self, identifier): return self._delegate.remove_key_definition(identifier)
    def clear_key_definitions(self): self._delegate.clear_key_definitions()
    def invalidateIndexes(self): self._delegate.invalidateIndexes()
