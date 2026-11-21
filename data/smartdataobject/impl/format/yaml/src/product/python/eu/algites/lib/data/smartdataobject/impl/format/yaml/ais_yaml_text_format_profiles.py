from eu.algites.lib.text.format.aicd_standard_text_format_profile import AIcdStandardTextFormatProfile
from eu.algites.lib.text.format.ain_text_reference_encoding import AInTextReferenceEncoding as E
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as M

class AIsYamlTextFormatProfiles:
    """Built-in YAML rendering profiles provided by this optional artifact."""
    _all = frozenset(M)
    _none = frozenset({M.NO_REFERENCES})
    YAML_STANDARD = AIcdStandardTextFormatProfile('yaml-standard-1', 'YAML', E.NONE, False, _none)
    YAML_NATIVE_REFERENCES = AIcdStandardTextFormatProfile('yaml-native-references-1', 'YAML', E.YAML_NATIVE, False, _all)
    YAML_DIAGNOSTIC = AIcdStandardTextFormatProfile('yaml-diagnostic-1', 'YAML', E.YAML_NATIVE, True, _all)

    def __new__(cls):
        raise TypeError('Static utility class')
