from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from .aii_rendering_output_format import AIiRenderingOutputFormat
class AInRenderingOutputBuiltinFormat(AIiRenderingOutputFormat, str, Enum, metaclass=AIcAbstractEnumMeta):
    DEFAULT = 'DEFAULT'
    PLAIN_TEXT = 'PLAIN_TEXT'
    XML = 'XML'
    JSON = 'JSON'
    def code(self) -> str: return self.value
