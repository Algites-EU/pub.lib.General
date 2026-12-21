"""Locale-independent textual serialization of supported scalar values."""
from decimal import Decimal
from math import isfinite

from eu.algites.lib.common.object.serialization.aii_textually_serializable import AIiTextuallySerializable


class AIsTextualSerializationUtils:
    @staticmethod
    def is_textually_serializable(aType: type) -> bool:
        return isinstance(aType, type) and (
            aType in (str, bool, int, float, Decimal)
            or issubclass(aType, AIiTextuallySerializable))

    @staticmethod
    def to_serialized_text(aValue: object) -> str:
        if isinstance(aValue, AIiTextuallySerializable):
            locText = aValue.to_serialized_text()
            if not isinstance(locText, str):
                raise ValueError('Serialized text must be a string')
            return locText
        if type(aValue) is bool:
            return 'true' if aValue else 'false'
        if type(aValue) in (str, int):
            return str(aValue)
        if type(aValue) is float and isfinite(aValue):
            return str(aValue)
        if type(aValue) is Decimal and aValue.is_finite():
            return format(aValue, 'f')
        raise ValueError(f'Unsupported textual serialization value: {type(aValue).__name__}')
