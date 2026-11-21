from eu.algites.lib.text.format.aicd_standard_text_format_profile import AIcdStandardTextFormatProfile
from eu.algites.lib.text.format.ain_text_reference_encoding import AInTextReferenceEncoding
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode
"""Process-scoped diagnostic text rendering profile, separate from wire codecs."""

class AIsSdoStringRenderingDefaults:
    """Hold the default profile; selection is resolved on every render call."""
    BUILTIN_DEFAULT_PROFILE = AIcdStandardTextFormatProfile(
        'algites-sdo-default-output_1', 'ALGITES_SDO', AInTextReferenceEncoding.NONE,
        True, frozenset(AInTextOutputObjectReferenceMode))
    _default_profile = BUILTIN_DEFAULT_PROFILE

    @classmethod
    def getDefaultProfile(cls):
        """Return the active default profile."""
        return cls._default_profile

    @classmethod
    def setDefaultProfile(cls, aProfile):
        """Reject missing identifiers and publish a new process default."""
        if (aProfile is None or not isinstance(aProfile.getId(), str)
                or not aProfile.getId().strip()
                or not isinstance(aProfile.getFormatTypeCode(), str)
                or not aProfile.getFormatTypeCode().strip()):
            raise ValueError('Default text profile must have an ID and format code')
        cls._default_profile = aProfile
