from __future__ import annotations
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
from typing import Any

from abc import ABC, abstractmethod
from typing import TYPE_CHECKING
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_field_json_schema import AIaDataObjectFieldJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_field_yaml_schema import AIaDataObjectFieldYamlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind

if TYPE_CHECKING:
    from .aing_diagnostic_information_parameter_type_1 import AIngDiagnosticInformationParameterType_1


from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
@AIcdDataObject(description='DiagnosticInformationParameterDefinition')
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition', schema_version=1)
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition', schema_version=1)
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DiagnosticInformationParameterDefinition')
class AIigDiagnosticInformationParameterDefinition_1(AIiDataObject, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Contract for DiagnosticInformationParameterDefinition."""


    __data_object_type_imports__ = {'AIngDiagnosticInformationParameterType_1': 'eu.algites.lib.diagnostic.catalog.aing_diagnostic_information_parameter_type_1:AIngDiagnosticInformationParameterType_1'}


    __xml_scalar_type_imports__ = {'Type': 'eu.algites.lib.diagnostic.catalog.aing_diagnostic_information_parameter_type_1:AIngDiagnosticInformationParameterType_1'}

    class CONST:
        """Stable key IDs and field names for this DataObject."""
        DATA_FIELD_NAME___ID = 'Id'
        SEMANTIC_FIELD_NAME___ID = 'Id'
        DATA_FIELD_NAME___TYPE = 'Type'
        SEMANTIC_FIELD_NAME___TYPE = 'Type'
        DATA_FIELD_NAME___DESCRIPTION = 'Description'
        SEMANTIC_FIELD_NAME___DESCRIPTION = 'Description'

    @AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Id', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Id', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, expected_type=str, order=0, min_item_count=1, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getId(self) -> str:
        """Return Canonical field Id. (required, cardinality 1..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Type', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Type', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, order=1, min_item_count=1, max_item_count=1, is_empty_allowed=False)
    @abstractmethod
    def getType(self) -> AIngDiagnosticInformationParameterType_1:
        """Return Canonical field Type. (required, cardinality 1..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Description', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Description', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=2, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getDescription(self) -> str:
        """Return Canonical field Description. (optional, cardinality 0..1)."""
        raise NotImplementedError
