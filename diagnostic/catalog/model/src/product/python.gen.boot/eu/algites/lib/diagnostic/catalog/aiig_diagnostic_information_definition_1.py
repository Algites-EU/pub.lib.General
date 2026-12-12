from __future__ import annotations
from typing import Any

from abc import ABC, abstractmethod
from typing import TYPE_CHECKING
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind

if TYPE_CHECKING:
    from .aiig_diagnostic_information_parameter_definition_1 import AIigDiagnosticInformationParameterDefinition_1
    from .aing_lifecycle_status_1 import AIngLifecycleStatus_1


from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
class AIigDiagnosticInformationDefinition_1(AIiDataObject):
    """Contract for DiagnosticInformationDefinition."""

    __data_object__ = AIcdDataObject(description='DiagnosticInformationDefinition')
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1)
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1)

    __data_object_type_imports__ = {'AIngLifecycleStatus_1': 'eu.algites.lib.diagnostic.catalog.aing_lifecycle_status_1:AIngLifecycleStatus_1', 'AIigDiagnosticInformationParameterDefinition_1': 'eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_parameter_definition_1:AIigDiagnosticInformationParameterDefinition_1'}

    __xml_schema__ = AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DiagnosticInformationDefinition')

    __xml_scalar_type_imports__ = {'LifecycleStatus': 'eu.algites.lib.diagnostic.catalog.aing_lifecycle_status_1:AIngLifecycleStatus_1'}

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

    __xml_repeated_fields__ = ('ParametersList', 'ReplacedByDefinitionIdsList')

    class CONST:
        """Stable key IDs and field names for this DataObject."""
        FIELD_NAME___ID = 'Id'
        FIELD_NAME___MESSAGE = 'Message'
        FIELD_NAME___HINT = 'Hint'
        FIELD_NAME___PARAMETERS = 'Parameters'
        FIELD_NAME___DOCUMENTATION_URL = 'DocumentationUrl'
        FIELD_NAME___LIFECYCLE_STATUS = 'LifecycleStatus'
        FIELD_NAME___INTRODUCED_IN_VERSION = 'IntroducedInVersion'
        FIELD_NAME___DEPRECATED_IN_VERSION = 'DeprecatedInVersion'
        FIELD_NAME___RETIRED_IN_VERSION = 'RetiredInVersion'
        FIELD_NAME___NOTICE = 'Notice'
        FIELD_NAME___REPLACED_BY_DEFINITION_IDS = 'ReplacedByDefinitionIds'
        FIELD_NAME___SYMBOLIC_NAME = 'SymbolicName'

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectField(dataFieldName='Id', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, expected_type=str, order=0, min_item_count=1, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getId(self) -> str:
        """Return Canonical field Id. (required, cardinality 1..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectField(dataFieldName='Message', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, expected_type=str, order=1, min_item_count=1, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getMessage(self) -> str:
        """Return Canonical field Message. (required, cardinality 1..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectField(dataFieldName='Hint', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=2, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getHint(self) -> str:
        """Return Canonical field Hint. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectField(dataFieldName='Parameters', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=AIiBoundedList, order=3, min_item_count=0, max_item_count=-1, is_empty_allowed=False)
    @abstractmethod
    def getParametersList(self) -> AIiBoundedList[AIigDiagnosticInformationParameterDefinition_1]:
        """Return Canonical field Parameters. (optional, cardinality 0..-1)."""
        raise NotImplementedError

    @AIaDataObjectField(dataFieldName='DocumentationUrl', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=4, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getDocumentationUrl(self) -> str:
        """Return Canonical field DocumentationUrl. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectField(dataFieldName='LifecycleStatus', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, order=5, min_item_count=1, max_item_count=1, is_empty_allowed=False)
    @abstractmethod
    def getLifecycleStatus(self) -> AIngLifecycleStatus_1:
        """Return Canonical field LifecycleStatus. (required, cardinality 1..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectField(dataFieldName='IntroducedInVersion', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=6, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getIntroducedInVersion(self) -> str:
        """Return Canonical field IntroducedInVersion. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectField(dataFieldName='DeprecatedInVersion', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=7, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getDeprecatedInVersion(self) -> str:
        """Return Canonical field DeprecatedInVersion. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectField(dataFieldName='RetiredInVersion', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=8, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getRetiredInVersion(self) -> str:
        """Return Canonical field RetiredInVersion. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectField(dataFieldName='Notice', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=9, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getNotice(self) -> str:
        """Return Canonical field Notice. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectField(dataFieldName='ReplacedByDefinitionIds', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=AIiBoundedList, order=10, min_item_count=0, max_item_count=-1, is_empty_allowed=False)
    @abstractmethod
    def getReplacedByDefinitionIdsList(self) -> AIiBoundedList[str]:
        """Return Canonical field ReplacedByDefinitionIds. (optional, cardinality 0..-1)."""
        raise NotImplementedError

    @AIaDataObjectField(dataFieldName='SymbolicName', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=11, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getSymbolicName(self) -> str:
        """Return Canonical field SymbolicName. (optional, cardinality 0..1)."""
        raise NotImplementedError

