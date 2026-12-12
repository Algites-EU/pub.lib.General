"""Generated mutable contract for AIigDiagnosticInformationDefinition_1."""
from __future__ import annotations
from typing import TypeVar, Generic
from abc import abstractmethod
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.diagnostic.catalog.impl.intf.aiigd_diagnostic_information_parameter_definition_1 import AIigdDiagnosticInformationParameterDefinition_1
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_definition_1 import AIigDiagnosticInformationDefinition_1
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject

TParametersListItem = TypeVar('TParametersListItem', bound='AIigdDiagnosticInformationParameterDefinition_1')


class AIigdDiagnosticInformationDefinition_1(AIigDiagnosticInformationDefinition_1, AIiSmartDataObject, Generic[TParametersListItem]):
    __data_object__ = AIcdDataObject(title='', description='DiagnosticInformationDefinition', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Presence-aware setters, raw getters and unsetters."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __xml_schema__ = AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DiagnosticInformationDefinition')
    __xml_schema_fields__ = {
        'Id': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Id', value_kind=AInXmlValueKind.ELEMENT),
        'Message': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Message', value_kind=AInXmlValueKind.ELEMENT),
        'Hint': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Hint', value_kind=AInXmlValueKind.ELEMENT),
        'ParametersList': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Parameters', value_kind=AInXmlValueKind.ELEMENT),
        'DocumentationUrl': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DocumentationUrl', value_kind=AInXmlValueKind.ELEMENT),
        'LifecycleStatus': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='LifecycleStatus', value_kind=AInXmlValueKind.ELEMENT),
        'IntroducedInVersion': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='IntroducedInVersion', value_kind=AInXmlValueKind.ELEMENT),
        'DeprecatedInVersion': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DeprecatedInVersion', value_kind=AInXmlValueKind.ELEMENT),
        'RetiredInVersion': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='RetiredInVersion', value_kind=AInXmlValueKind.ELEMENT),
        'Notice': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Notice', value_kind=AInXmlValueKind.ELEMENT),
        'ReplacedByDefinitionIdsList': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='ReplacedByDefinitionIds', value_kind=AInXmlValueKind.ELEMENT),
        'SymbolicName': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='SymbolicName', value_kind=AInXmlValueKind.ELEMENT),
    }
    __field_labels__ = {**getattr(AIigDiagnosticInformationDefinition_1, '__field_labels__', {}),
        'Id': AIaFieldLabel(label='Id', roleCode='field.name', labels=()),
        'Message': AIaFieldLabel(label='Message', roleCode='field.name', labels=()),
        'Hint': AIaFieldLabel(label='Hint', roleCode='field.name', labels=()),
        'ParametersList': AIaFieldLabel(label='Parameters list', roleCode='field.name', labels=()),
        'DocumentationUrl': AIaFieldLabel(label='Documentation url', roleCode='field.name', labels=()),
        'LifecycleStatus': AIaFieldLabel(label='Lifecycle status', roleCode='field.name', labels=()),
        'IntroducedInVersion': AIaFieldLabel(label='Introduced in version', roleCode='field.name', labels=()),
        'DeprecatedInVersion': AIaFieldLabel(label='Deprecated in version', roleCode='field.name', labels=()),
        'RetiredInVersion': AIaFieldLabel(label='Retired in version', roleCode='field.name', labels=()),
        'Notice': AIaFieldLabel(label='Notice', roleCode='field.name', labels=()),
        'ReplacedByDefinitionIdsList': AIaFieldLabel(label='Replaced by definition ids list', roleCode='field.name', labels=()),
        'SymbolicName': AIaFieldLabel(label='Symbolic name', roleCode='field.name', labels=()),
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
    def setMessage(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Message(self) -> object: ...

    @abstractmethod
    def _isPresent_Message(self) -> bool: ...

    @abstractmethod
    def _unset_Message(self) -> None: ...

    @abstractmethod
    def _setEmpty_Message(self) -> None: ...

    @abstractmethod
    def _isEmpty_Message(self) -> bool: ...

    @abstractmethod
    def setHint(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Hint(self) -> object: ...

    @abstractmethod
    def _isPresent_Hint(self) -> bool: ...

    @abstractmethod
    def _unset_Hint(self) -> None: ...

    @abstractmethod
    def _setEmpty_Hint(self) -> None: ...

    @abstractmethod
    def _isEmpty_Hint(self) -> bool: ...

    @abstractmethod
    def getParametersList(self) -> AIiBoundedList[TParametersListItem]: ...

    @abstractmethod
    def _getRaw_ParametersList(self) -> AIiBoundedList[TParametersListItem]: ...

    @abstractmethod
    def _isPresent_ParametersList(self) -> bool: ...

    @abstractmethod
    def _unset_ParametersList(self) -> None: ...

    @abstractmethod
    def setDocumentationUrl(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_DocumentationUrl(self) -> object: ...

    @abstractmethod
    def _isPresent_DocumentationUrl(self) -> bool: ...

    @abstractmethod
    def _unset_DocumentationUrl(self) -> None: ...

    @abstractmethod
    def _setEmpty_DocumentationUrl(self) -> None: ...

    @abstractmethod
    def _isEmpty_DocumentationUrl(self) -> bool: ...

    @abstractmethod
    def setLifecycleStatus(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_LifecycleStatus(self) -> object: ...

    @abstractmethod
    def _isPresent_LifecycleStatus(self) -> bool: ...

    @abstractmethod
    def _unset_LifecycleStatus(self) -> None: ...

    @abstractmethod
    def setIntroducedInVersion(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_IntroducedInVersion(self) -> object: ...

    @abstractmethod
    def _isPresent_IntroducedInVersion(self) -> bool: ...

    @abstractmethod
    def _unset_IntroducedInVersion(self) -> None: ...

    @abstractmethod
    def _setEmpty_IntroducedInVersion(self) -> None: ...

    @abstractmethod
    def _isEmpty_IntroducedInVersion(self) -> bool: ...

    @abstractmethod
    def setDeprecatedInVersion(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_DeprecatedInVersion(self) -> object: ...

    @abstractmethod
    def _isPresent_DeprecatedInVersion(self) -> bool: ...

    @abstractmethod
    def _unset_DeprecatedInVersion(self) -> None: ...

    @abstractmethod
    def _setEmpty_DeprecatedInVersion(self) -> None: ...

    @abstractmethod
    def _isEmpty_DeprecatedInVersion(self) -> bool: ...

    @abstractmethod
    def setRetiredInVersion(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_RetiredInVersion(self) -> object: ...

    @abstractmethod
    def _isPresent_RetiredInVersion(self) -> bool: ...

    @abstractmethod
    def _unset_RetiredInVersion(self) -> None: ...

    @abstractmethod
    def _setEmpty_RetiredInVersion(self) -> None: ...

    @abstractmethod
    def _isEmpty_RetiredInVersion(self) -> bool: ...

    @abstractmethod
    def setNotice(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Notice(self) -> object: ...

    @abstractmethod
    def _isPresent_Notice(self) -> bool: ...

    @abstractmethod
    def _unset_Notice(self) -> None: ...

    @abstractmethod
    def _setEmpty_Notice(self) -> None: ...

    @abstractmethod
    def _isEmpty_Notice(self) -> bool: ...

    @abstractmethod
    def _getRaw_ReplacedByDefinitionIdsList(self) -> object: ...

    @abstractmethod
    def _isPresent_ReplacedByDefinitionIdsList(self) -> bool: ...

    @abstractmethod
    def _unset_ReplacedByDefinitionIdsList(self) -> None: ...

    @abstractmethod
    def setSymbolicName(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_SymbolicName(self) -> object: ...

    @abstractmethod
    def _isPresent_SymbolicName(self) -> bool: ...

    @abstractmethod
    def _unset_SymbolicName(self) -> None: ...

    @abstractmethod
    def _setEmpty_SymbolicName(self) -> None: ...

    @abstractmethod
    def _isEmpty_SymbolicName(self) -> bool: ...
