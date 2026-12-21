"""Nominal enum-item contract for canonical serialized values."""
from abc import abstractmethod
from eu.algites.lib.common.object.serialization.aii_textually_serializable import AIiTextuallySerializable
from eu.algites.lib.common.object.serialization.ais_textual_serialization_utils import AIsTextualSerializationUtils


class AIiEnumItem(AIiTextuallySerializable, abstract=True):
    @abstractmethod
    def code(self) -> str | int | bool:
        """Return the exact schema wire code."""
        ...

    def to_serialized_text(self) -> str:
        return AIsTextualSerializationUtils.to_serialized_text(self.code())
