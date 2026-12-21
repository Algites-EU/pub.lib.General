from __future__ import annotations
from typing import TypeVar
from collections.abc import Callable
from eu.algites.lib.common.list.aicd_bounded_list_validation_issue import AIcdBoundedListValidationIssue
from collections.abc import Mapping, MutableMapping
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.set.aii_multi_mapped_set import AIiMultiMappedSet, K
from eu.algites.lib.common.list.aii_key_definition import AIiKeyDefinition

T = TypeVar("T")
from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet

class AIcSdoSetView(AIiBoundedSet[T]):
    """Field-bound set, with attachment only on effective mutation."""
    def __init__(self, owner, name, mapped=False, read_only=False):
        self.owner, self.name, self.mapped, self.read_only = owner, name, mapped, read_only
        self.prototype = self._new_candidate()
    def _new_candidate(self):
        value = self.owner._newCollectionField(self.name, self.mapped)
        default = self.owner.get_EffectiveField(self.name)
        if isinstance(default, AIiBoundedSet): value.addAll(default)
        return value
    def _current(self): return self.owner._sdo_values.get(self.name, self.prototype)
    def _project(self, value): return self.owner._read_only_value(value) if self.read_only else value
    def _mutate(self, callback, attach_empty=False):
        if self.read_only: raise TypeError('Read-only set')
        if self.name in self.owner._sdo_values: return callback(self._current())
        candidate = self._new_candidate()
        result = callback(candidate)
        if candidate != self._current() or attach_empty: self.owner.set_RawField(self.name, candidate)
        return result
    def __len__(self): return len(self._current())
    def __iter__(self): return (self._project(value) for value in self._current())
    def __contains__(self, value): return any(v == value for v in self)
    def isReadOnly(self): return self.read_only
    def getMinSize(self): return self._current().getMinSize()
    def getMaxSize(self): return self._current().getMaxSize()
    def getMutationPolicy(self): return self._current().getMutationPolicy()
    def isValid(self) -> bool: return self._current().isValid()
    def getValidationIssues(self) -> list[AIcdBoundedListValidationIssue]: return self._current().getValidationIssues()
    def add(self, value): return self._mutate(lambda s: s.add(value))
    def discard(self, value): return self._mutate(lambda s: s.discard(value))
    def clear(self): return self._mutate(lambda s: s.clear())
    def addAll(self, values): return self._mutate(lambda s: s.addAll(values))
    def removeAll(self, values): return self._mutate(lambda s: s.removeAll(values))
    def retainAll(self, values): return self._mutate(lambda s: s.retainAll(values))
    def modifyAtomically(self, aChange: Callable[[AIiBoundedSet[T]], object]) -> None: self._mutate(lambda s: s.modifyAtomically(aChange))
    @classmethod
    def _from_iterable(cls, values):
        result = AIcBoundedSet()
        result.addAll(values)
        return result

class _KeyMap(MutableMapping):
    def __init__(self, owner, source):
        self.owner, self.source = owner, source
    def __getitem__(self, key): return tuple(self.owner._project(v) for v in self.source()[key])
    def __iter__(self): return iter(self.source())
    def __len__(self): return len(self.source())
    def __setitem__(self, key, value): raise TypeError('Key map does not support insertion')
    def __delitem__(self, key):
        if self.owner.read_only: raise TypeError('Read-only set')
        del self.source()[key]
    def clear(self):
        if self.owner.read_only: raise TypeError('Read-only set')
        self.source().clear()

class AIcSdoMultiMappedSetView(AIcSdoSetView[T], AIiMultiMappedSet[T]):
    def __init__(self, owner, name, mapped=True, read_only=False):
        super().__init__(owner, name, mapped, read_only)
        self.maps = {}
        self.single_map = _KeyMap(self, lambda: self._current().get_one_key_map())
    def key_definition(self, identifier: str) -> AIiKeyDefinition[T, object] | None: return self._current().key_definition(identifier)
    def get_key_count(self) -> int: return self._current().get_key_count()
    def is_dynamic_key_defs_set(self) -> bool: return not self.read_only and self._current().is_dynamic_key_defs_set()
    def add_key_definition(self, definition: AIiKeyDefinition[T, object]) -> None:
        self._mutate(lambda s: s.add_key_definition(definition), True)
    def remove_key_definition(self, identifier: str) -> bool:
        return self._mutate(lambda s: s.remove_key_definition(identifier))
    def clear_key_definitions(self) -> None: self._mutate(lambda s: s.clear_key_definitions())
    def map_by_key_type(self, definition: AIiKeyDefinition[T, K]) -> MutableMapping[K, tuple[T, ...]]:
        self._current().map_by_key_type(definition)
        if id(definition) not in self.maps:
            self.maps[id(definition)] = _KeyMap(self, lambda: self._current().map_by_key_type(definition))
        return self.maps[id(definition)]
    def get_one_key_map(self) -> MutableMapping[object, tuple[T, ...]]:
        self._current().get_one_key_map()
        return self.single_map
