"""Standard Algites JSON/YAML/XML profile extension."""
from abc import abstractmethod
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from .aii_text_format_profile import AIiTextFormatProfile
from .ain_text_reference_encoding import AInTextReferenceEncoding
from .ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode

class AIiStandardTextFormatProfile(AIiTextFormatProfile, abstract=True):
    """Standard formats additionally declare reference handling and diagnostics."""
    @abstractmethod
    def getReferenceEncoding(self) -> AInTextReferenceEncoding: ...
    @abstractmethod
    def isDiagnostic(self) -> bool: ...
    @abstractmethod
    def isReferenceModeSupported(self, aMode: AInTextOutputObjectReferenceMode) -> bool: ...
