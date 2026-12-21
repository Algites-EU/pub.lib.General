"""Transparent recursive choice; immutable containers, potentially mutable objects."""
from __future__ import annotations
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from dataclasses import dataclass
from eu.algites.lib.common.scalar.aii_variant_scalar import AIiVariantScalar
from .aii_variant_data_object import AIiVariantDataObject

class AIiVariantValue(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    __slots__ = ()

@dataclass(frozen=True, slots=True)
class ScalarValue(AIiVariantValue):
    value: AIiVariantScalar
    def __post_init__(self):
        if not isinstance(self.value, AIiVariantScalar): raise TypeError('Expected variant scalar')

@dataclass(frozen=True, slots=True)
class ObjectValue(AIiVariantValue):
    value: AIiVariantDataObject
    def __post_init__(self):
        if not isinstance(self.value, AIiVariantDataObject): raise TypeError('Expected variant object')

@dataclass(frozen=True, slots=True)
class ListValue(AIiVariantValue):
    value: tuple[AIiVariantValue, ...]
    def __post_init__(self):
        object.__setattr__(self, 'value', tuple(self.value))
        if not all(isinstance(item, AIiVariantValue) for item in self.value): raise TypeError('Expected variant values')

AIiVariantValue.ScalarValue = ScalarValue
AIiVariantValue.ObjectValue = ObjectValue
AIiVariantValue.ListValue = ListValue
