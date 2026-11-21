from dataclasses import dataclass
from eu.algites.lib.text.format.ain_text_format_type import AInTextFormatType
from eu.algites.lib.text.format.ain_text_reference_encoding import AInTextReferenceEncoding
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode

@dataclass(frozen=True, slots=True)
class AIcdTextFormatProfile:
    """Immutable serializable profile descriptor."""
    id: str
    format_type: AInTextFormatType
    reference_encoding: AInTextReferenceEncoding
    diagnostic: bool
    supported_modes: frozenset[AInTextOutputObjectReferenceMode]
    def is_reference_mode_supported(self, mode: AInTextOutputObjectReferenceMode) -> bool:
        return mode in self.supported_modes

    def getId(self) -> str: return self.id
    def getFormatTypeCode(self) -> str: return self.format_type.code()
    def getReferenceEncoding(self) -> AInTextReferenceEncoding: return self.reference_encoding
    def isDiagnostic(self) -> bool: return self.diagnostic
    def isReferenceModeSupported(self, aMode: AInTextOutputObjectReferenceMode) -> bool:
        return aMode in self.supported_modes
