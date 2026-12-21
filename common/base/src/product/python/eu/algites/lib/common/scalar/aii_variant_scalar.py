"""Immutable scalar choice shared by DataObjects, codecs and code generators."""
from __future__ import annotations
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

from dataclasses import dataclass
from decimal import Decimal


class AIiVariantScalar(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    __slots__ = ()

    @staticmethod
    def fromValue(aValue: object) -> AIiVariantScalar:
        if isinstance(aValue, AIiVariantScalar):
            return aValue
        if aValue is None:
            return _NULL
        if type(aValue) is bool:
            return _TRUE if aValue else _FALSE
        if type(aValue) is str:
            return StringValue(aValue)
        if type(aValue) is int:
            return IntegerValue(aValue)
        if isinstance(aValue, Decimal):
            return DecimalValue(aValue)
        if type(aValue) is float:
            return DecimalValue(Decimal(str(aValue)))
        raise TypeError('Not a supported scalar: ' + repr(type(aValue)))

    def toWireValue(self) -> str | int | Decimal | bool | None:
        return self.value


@dataclass(frozen=True, slots=True)
class StringValue(AIiVariantScalar):
    value: str

    def __post_init__(self):
        if type(self.value) is not str: raise TypeError("Expected str")


@dataclass(frozen=True, slots=True)
class IntegerValue(AIiVariantScalar):
    value: int

    def __post_init__(self):
        if type(self.value) is not int: raise TypeError("Expected int")


@dataclass(frozen=True, slots=True)
class DecimalValue(AIiVariantScalar):
    value: Decimal

    def __post_init__(self):
        if not isinstance(self.value, Decimal): raise TypeError("Expected Decimal")
        if not self.value.is_finite():
            raise ValueError('Non-finite scalar decimal')


@dataclass(frozen=True, slots=True)
class BooleanValue(AIiVariantScalar):
    value: bool

    def __post_init__(self):
        if type(self.value) is not bool: raise TypeError("Expected bool")


@dataclass(frozen=True, slots=True)
class NullValue(AIiVariantScalar):
    value = None


AIiVariantScalar.StringValue = StringValue
AIiVariantScalar.IntegerValue = IntegerValue
AIiVariantScalar.DecimalValue = DecimalValue
AIiVariantScalar.BooleanValue = BooleanValue
AIiVariantScalar.NullValue = NullValue
_NULL = NullValue()
_TRUE = BooleanValue(True)
_FALSE = BooleanValue(False)
