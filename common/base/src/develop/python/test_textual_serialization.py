from decimal import Decimal
from enum import Enum
import pytest
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem
from eu.algites.lib.common.object.serialization.aii_textually_serializable import AIiTextuallySerializable

from eu.algites.lib.common.object.serialization.ais_textual_serialization_utils import AIsTextualSerializationUtils as U


class AInTestCode(AIiEnumItem, Enum, metaclass=AIcAbstractEnumMeta):
    ITEM = 42

    def code(self) -> int:
        return self.value


class AIcCustom(AIiTextuallySerializable):
    def to_serialized_text(self) -> str:
        return 'external'


@pytest.mark.parametrize('aValue,aText', [(AInTestCode.ITEM, '42'), (True, 'true'),
    (Decimal('1.2300'), '1.2300'), (12345678901234567890, '12345678901234567890'),
    (AIcCustom(), 'external'), ('', '')])
def test_supported_values(aValue, aText):
    assert U.is_textually_serializable(type(aValue))
    assert U.to_serialized_text(aValue) == aText


@pytest.mark.parametrize('aValue', [[], {}, None, float('nan'), Decimal('Infinity')])
def test_unsupported_values(aValue):
    with pytest.raises(ValueError):
        U.to_serialized_text(aValue)


def test_nominal_contract():
    class AIcUnrelated:
        def to_serialized_text(self) -> str:
            return 'external'
    assert not U.is_textually_serializable(AIcUnrelated)
    with pytest.raises(ValueError):
        U.to_serialized_text(AIcUnrelated())
    assert isinstance(AInTestCode.ITEM, AIiTextuallySerializable)
    assert AInTestCode.ITEM.to_serialized_text() == '42'
    with pytest.raises(TypeError):
        class AInIncomplete(AIiEnumItem, Enum, metaclass=AIcAbstractEnumMeta):
            ITEM = 1
