"""XML Schema identity of an XML DataObject contract."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry
from dataclasses import dataclass
from .ain_xml_object_definition_kind import AInXmlObjectDefinitionKind


@dataclass(frozen=True, slots=True)
class AIaDataObjectXmlSchema:
    """XML declaration kind and QName for the format-specific DataObject."""
    definition_kind: AInXmlObjectDefinitionKind = AInXmlObjectDefinitionKind.TYPE
    namespace: str = ''
    namespace_local_name: str = ''

    # Optional schema location, independent of the namespace URI.
    schema_location: str = ''

    def __call__(self, target):
        """Attach this declaration to the decorated contract."""
        AIsAnnotationRegistry.registerAnnotation(target, self)

        return target
