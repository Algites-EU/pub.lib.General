"""XML Schema wire metadata for a DataObject getter."""
from eu.algites.lib.common.techbase.annotation.ais_annotation_registry import AIsAnnotationRegistry

from typing import TypeVar

_T = TypeVar("_T")
from dataclasses import dataclass
from .ain_xml_value_kind import AInXmlValueKind


@dataclass(frozen=True, slots=True)
class AIaDataObjectFieldXmlSchema:
    """XML QName and ELEMENT/ATTRIBUTE kind; shared field order is elsewhere."""
    namespace: str = ''
    namespace_local_name: str = ''
    value_kind: AInXmlValueKind = AInXmlValueKind.ELEMENT
    collection_item_element_name: str = ""
    collection_item_element_namespace: str = ""
    embedded: bool = False

    def __call__(self, target: _T) -> _T:
        """Attach XML wire metadata to a getter or CHOICE alternative."""
        AIsAnnotationRegistry.registerAnnotation(target, self)
        return target
