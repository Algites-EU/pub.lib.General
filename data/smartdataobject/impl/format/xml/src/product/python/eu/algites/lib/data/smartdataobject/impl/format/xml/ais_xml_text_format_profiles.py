from eu.algites.lib.text.format.aicd_standard_text_format_profile import AIcdStandardTextFormatProfile
from eu.algites.lib.text.format.ain_text_reference_encoding import AInTextReferenceEncoding as E
from eu.algites.lib.text.format.ain_text_output_object_reference_mode import AInTextOutputObjectReferenceMode as M

class AIsXmlTextFormatProfiles:
    """Built-in XML rendering profiles provided by this optional artifact."""
    _all = frozenset(M)
    _none = frozenset({M.NO_REFERENCES})
    XML_XSD = AIcdStandardTextFormatProfile('xml-xsd-1', 'XML', E.XML_SCHEMA, False, _none)
    XML_DIAGNOSTIC = AIcdStandardTextFormatProfile('xml-diagnostic-1', 'XML', E.XML_DIAGNOSTIC, True, _all)

    def __new__(cls):
        raise TypeError('Static utility class')
