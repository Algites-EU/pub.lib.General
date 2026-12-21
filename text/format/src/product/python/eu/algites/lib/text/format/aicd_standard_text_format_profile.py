"""Immutable standard rendering profile, with open-ended format codes."""
from dataclasses import dataclass
from .aii_standard_text_format_profile import AIiStandardTextFormatProfile
from .ain_text_reference_encoding import AInTextReferenceEncoding
from .ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode

@dataclass(frozen=True, slots=True)
class AIcdStandardTextFormatProfile(AIiStandardTextFormatProfile):
    id: str
    format_type_code: str
    reference_encoding: AInTextReferenceEncoding
    diagnostic: bool
    supported_modes: frozenset[AInTextOutputObjectReferenceMode]

    def __post_init__(self):
        if not isinstance(self.id, str) or not self.id.strip(): raise ValueError('Blank profile ID')
        if not isinstance(self.format_type_code, str) or not self.format_type_code.strip(): raise ValueError('Blank format code')
        if not self.supported_modes: raise ValueError('Profile must declare supported reference modes')

    def getId(self) -> str: return self.id
    def getFormatTypeCode(self) -> str: return self.format_type_code
    def getReferenceEncoding(self) -> AInTextReferenceEncoding: return self.reference_encoding
    def isDiagnostic(self) -> bool: return self.diagnostic
    def isReferenceModeSupported(self, aMode: AInTextOutputObjectReferenceMode) -> bool:
        return aMode in self.supported_modes
