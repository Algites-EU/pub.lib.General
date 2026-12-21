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
    from .aing_identifier_conversion_style_1 import AIngIdentifierConversionStyle_1


from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
@AIcdDataObject(description='IdentifierConvention')
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention', schema_version=1)
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention', schema_version=1)
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd', namespace_local_name='IdentifierConvention')
class AIigIdentifierConvention_1(AIiDataObject, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Contract for IdentifierConvention."""


    __data_object_type_imports__ = {'AIngIdentifierConversionStyle_1': 'eu.algites.lib.naming.convention.aing_identifier_conversion_style_1:AIngIdentifierConversionStyle_1'}


    __xml_scalar_type_imports__ = {'ConversionStyle': 'eu.algites.lib.naming.convention.aing_identifier_conversion_style_1:AIngIdentifierConversionStyle_1'}

    class CONST:
        """Stable key IDs and field names for this DataObject."""
        DATA_FIELD_NAME___REGEXP = 'Regexp'
        SEMANTIC_FIELD_NAME___REGEXP = 'Regexp'
        DATA_FIELD_NAME___CONVERSION_STYLE = 'ConversionStyle'
        SEMANTIC_FIELD_NAME___CONVERSION_STYLE = 'ConversionStyle'
        DATA_FIELD_NAME___NAME = 'name'
        SEMANTIC_FIELD_NAME___NAME = 'Name'

    @AIaDataObjectFieldXmlSchema(namespace='', namespace_local_name='Regexp', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Regexp', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, expected_type=str, order=0, min_item_count=1, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getRegexp(self) -> str:
        """Return Canonical field Regexp. (required, cardinality 1..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldXmlSchema(namespace='', namespace_local_name='ConversionStyle', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='ConversionStyle', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, order=1, min_item_count=0, max_item_count=1, is_empty_allowed=False)
    @abstractmethod
    def getConversionStyle(self) -> AIngIdentifierConversionStyle_1:
        """Return Canonical field ConversionStyle. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldStringConstraints(min_length=1)
    @AIaDataObjectFieldXmlSchema(namespace='', namespace_local_name='name', value_kind=AInXmlValueKind.ATTRIBUTE)
    @AIaDataObjectField(dataFieldName='name', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, expected_type=str, order=2, min_item_count=1, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getName(self) -> str:
        """Return Canonical field name. (required, cardinality 1..1)."""
        raise NotImplementedError
