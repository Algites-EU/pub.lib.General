from eu.algites.lib.text.format.aicd_standard_text_format_profile import AIcdStandardTextFormatProfile
from eu.algites.lib.text.format.ain_text_reference_encoding import AInTextReferenceEncoding as E
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as M

class AIsJsonTextFormatProfiles:
    """Built-in JSON rendering profiles provided by this optional artifact."""
    _all = frozenset(M)
    _none = frozenset({M.NO_REFERENCES})
    JSON_STANDARD = AIcdStandardTextFormatProfile('json-standard-1', 'JSON', E.NONE, False, _none)
    JSON_DOTNET_PRESERVE = AIcdStandardTextFormatProfile('json-dotnet-preserve-1', 'JSON', E.JSON_DOTNET, False,
        frozenset({M.ALL_OBJECTS, M.CYCLIC_REFERENCES_ONLY, M.REPEATED_OBJECTS}))
    JSON_DIAGNOSTIC = AIcdStandardTextFormatProfile('json-diagnostic-1', 'JSON', E.JSON_DIAGNOSTIC, True, _all)

    def __new__(cls):
        raise TypeError('Static utility class')
