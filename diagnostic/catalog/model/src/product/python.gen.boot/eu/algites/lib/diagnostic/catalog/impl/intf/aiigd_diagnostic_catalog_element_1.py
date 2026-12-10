"""Generated mutable contract for AIigDiagnosticCatalogElement_1."""
from __future__ import annotations
from typing import TypeVar, Generic
from abc import abstractmethod
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.diagnostic.catalog.impl.intf.aiigd_diagnostic_information_definition_1 import AIigdDiagnosticInformationDefinition_1
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_catalog_element_1 import AIigDiagnosticCatalogElement_1
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject

TDefinitionsListItem = TypeVar('TDefinitionsListItem', bound='AIigdDiagnosticInformationDefinition_1')


class AIigdDiagnosticCatalogElement_1(AIigDiagnosticCatalogElement_1, AIiSmartDataObject, Generic[TDefinitionsListItem]):
    __data_object__ = AIcdDataObject(title='', description='DiagnosticCatalogElement', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Presence-aware setters, raw getters and unsetters."""
    __xml_schema__ = AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.ELEMENT, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DiagnosticCatalog')
    __xml_schema_fields__ = {
        'Id': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Id', value_kind=AInXmlValueKind.ELEMENT),
        'DefinitionsList': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Definitions', value_kind=AInXmlValueKind.ELEMENT),
    }
    __field_labels__ = {**getattr(AIigDiagnosticCatalogElement_1, '__field_labels__', {}),
        'Id': AIaFieldLabel(label='Id', roleCode='field.name', labels=()),
        'DefinitionsList': AIaFieldLabel(label='Definitions list', roleCode='field.name', labels=()),
    }

    @abstractmethod
    def setId(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Id(self) -> object: ...

    @abstractmethod
    def _isPresent_Id(self) -> bool: ...

    @abstractmethod
    def _unset_Id(self) -> None: ...

    @abstractmethod
    def _setEmpty_Id(self) -> None: ...

    @abstractmethod
    def _isEmpty_Id(self) -> bool: ...

    @abstractmethod
    def getDefinitionsList(self) -> AIiBoundedList[TDefinitionsListItem]: ...

    @abstractmethod
    def _getRaw_DefinitionsList(self) -> AIiBoundedList[TDefinitionsListItem]: ...

    @abstractmethod
    def _isPresent_DefinitionsList(self) -> bool: ...

    @abstractmethod
    def _unset_DefinitionsList(self) -> None: ...
