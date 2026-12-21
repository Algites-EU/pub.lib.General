from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from eu.algites.lib.common.enums.aii_enum_item import AIiEnumItem

class AInTextFormatType(AIiEnumItem, str, Enum, metaclass=AIcAbstractEnumMeta):
    """Built-in text syntax categories."""
    JSON = 'JSON'
    YAML = 'YAML'
    XML = 'XML'

    def code(self) -> str:
        """Return the stable external format code."""
        return self.value
