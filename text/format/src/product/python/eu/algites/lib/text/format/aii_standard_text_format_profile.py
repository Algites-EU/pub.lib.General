"""Standard Algites JSON/YAML/XML profile extension."""
from typing import Protocol
from .aii_text_format_profile import AIiTextFormatProfile
from .ain_text_reference_encoding import AInTextReferenceEncoding
from .ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode

class AIiStandardTextFormatProfile(AIiTextFormatProfile, Protocol):
    """Standard formats additionally declare reference handling and diagnostics."""
    def getReferenceEncoding(self) -> AInTextReferenceEncoding: ...
    def isDiagnostic(self) -> bool: ...
    def isReferenceModeSupported(self, aMode: AInTextOutputObjectReferenceMode) -> bool: ...
