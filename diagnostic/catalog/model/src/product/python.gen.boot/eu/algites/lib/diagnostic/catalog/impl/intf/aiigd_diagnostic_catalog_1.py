"""Generated mutable contract for AIigDiagnosticCatalog_1."""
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
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_catalog_1 import AIigDiagnosticCatalog_1
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject

TDefinitionsListItem = TypeVar('TDefinitionsListItem', bound='AIigdDiagnosticInformationDefinition_1')


class AIigdDiagnosticCatalog_1(AIigDiagnosticCatalog_1, AIiSmartDataObject, Generic[TDefinitionsListItem]):
    __data_object__ = AIcdDataObject(title='', description='DiagnosticCatalog', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Presence-aware setters, raw getters and unsetters."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog', schema_version=1, schema_url='https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog', schema_version=1, schema_url='https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __xml_schema__ = AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DiagnosticCatalog')
    __xml_schema_fields__ = {
        'Id': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Id', value_kind=AInXmlValueKind.ELEMENT),
        'DefinitionsList': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Definitions', value_kind=AInXmlValueKind.ELEMENT),
    }
    __field_labels__ = {**getattr(AIigDiagnosticCatalog_1, '__field_labels__', {}),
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
