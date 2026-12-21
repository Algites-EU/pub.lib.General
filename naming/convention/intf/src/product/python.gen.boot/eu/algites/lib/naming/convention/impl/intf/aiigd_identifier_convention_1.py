"""Generated mutable contract for AIigIdentifierConvention_1."""
from __future__ import annotations
from abc import abstractmethod
from eu.algites.lib.naming.convention.aiig_identifier_convention_1 import AIigIdentifierConvention_1
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.aii_typed_smart_data_object import AIiTypedSmartDataObject


@AIcdDataObject(title='', description='IdentifierConvention', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd', namespace_local_name='IdentifierConvention')
class AIigdIdentifierConvention_1(AIigIdentifierConvention_1, AIiTypedSmartDataObject, abstract=True):
    """Presence-aware setters, raw getters and unsetters."""
    __field_labels__ = {**getattr(AIigIdentifierConvention_1, '__field_labels__', {}),
        'Regexp': AIaFieldLabel(label='Regexp', roleCode='field.name', labels=()),
        'ConversionStyle': AIaFieldLabel(label='Conversion style', roleCode='field.name', labels=()),
        'Name': AIaFieldLabel(label='Name', roleCode='field.name', labels=()),
    }

    @abstractmethod
    def setRegexp(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Regexp(self) -> object: ...

    @abstractmethod
    def _isPresent_Regexp(self) -> bool: ...

    @abstractmethod
    def _unset_Regexp(self) -> None: ...

    @abstractmethod
    def _setEmpty_Regexp(self) -> None: ...

    @abstractmethod
    def _isEmpty_Regexp(self) -> bool: ...

    @abstractmethod
    def setConversionStyle(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_ConversionStyle(self) -> object: ...

    @abstractmethod
    def _isPresent_ConversionStyle(self) -> bool: ...

    @abstractmethod
    def _unset_ConversionStyle(self) -> None: ...

    @abstractmethod
    def setName(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Name(self) -> object: ...

    @abstractmethod
    def _isPresent_Name(self) -> bool: ...

    @abstractmethod
    def _unset_Name(self) -> None: ...

    @abstractmethod
    def _setEmpty_Name(self) -> None: ...

    @abstractmethod
    def _isEmpty_Name(self) -> bool: ...
