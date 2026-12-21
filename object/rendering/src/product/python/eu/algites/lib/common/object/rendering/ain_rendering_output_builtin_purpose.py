from enum import Enum
from eu.algites.lib.common.techbase.aic_abstract_enum_meta import AIcAbstractEnumMeta
from .aii_rendering_output_purpose import AIiRenderingOutputPurpose
class AInRenderingOutputBuiltinPurpose(AIiRenderingOutputPurpose, str, Enum, metaclass=AIcAbstractEnumMeta):
    DEFAULT = 'DEFAULT'
    USER = 'USER'
    SYSTEM = 'SYSTEM'
    DEBUG = 'DEBUG'
    def code(self) -> str: return self.value
