"""Generated mutable contract for AIigDiagnosticInformationParameterDefinition_1."""
from __future__ import annotations
from abc import abstractmethod
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_parameter_definition_1 import AIigDiagnosticInformationParameterDefinition_1
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject


class AIigdDiagnosticInformationParameterDefinition_1(AIigDiagnosticInformationParameterDefinition_1, AIiSmartDataObject):
    __data_object__ = AIcdDataObject(title='', description='DiagnosticInformationParameterDefinition', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Presence-aware setters, raw getters and unsetters."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __xml_schema__ = AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='DiagnosticInformationParameterDefinition')
    __xml_schema_fields__ = {
        'Id': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Id', value_kind=AInXmlValueKind.ELEMENT),
        'Type': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Type', value_kind=AInXmlValueKind.ELEMENT),
        'Description': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.xsd', namespace_local_name='Description', value_kind=AInXmlValueKind.ELEMENT),
    }
    __field_labels__ = {**getattr(AIigDiagnosticInformationParameterDefinition_1, '__field_labels__', {}),
        'Id': AIaFieldLabel(label='Id', roleCode='field.name', labels=()),
        'Type': AIaFieldLabel(label='Type', roleCode='field.name', labels=()),
        'Description': AIaFieldLabel(label='Description', roleCode='field.name', labels=()),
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
    def setType(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Type(self) -> object: ...

    @abstractmethod
    def _isPresent_Type(self) -> bool: ...

    @abstractmethod
    def _unset_Type(self) -> None: ...

    @abstractmethod
    def setDescription(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Description(self) -> object: ...

    @abstractmethod
    def _isPresent_Description(self) -> bool: ...

    @abstractmethod
    def _unset_Description(self) -> None: ...

    @abstractmethod
    def _setEmpty_Description(self) -> None: ...

    @abstractmethod
    def _isEmpty_Description(self) -> bool: ...
