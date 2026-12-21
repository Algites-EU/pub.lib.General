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
    from .aing_name_fragments_segment_value_kind_1 import AIngNameFragmentsSegmentValueKind_1
    from .aiig_name_fragments_segment_value_content_1 import AIigNameFragmentsSegmentValueContent_1


from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
@AIcdDataObject(description='NameFragmentsSegmentValue')
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValue', schema_version=1)
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValue', schema_version=1)
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd', namespace_local_name='NameFragmentsSegmentValue')
class AIigNameFragmentsSegmentValue_1(AIiDataObject, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Contract for NameFragmentsSegmentValue."""


    __data_object_type_imports__ = {'AIngNameFragmentsSegmentValueKind_1': 'eu.algites.lib.naming.convention.aing_name_fragments_segment_value_kind_1:AIngNameFragmentsSegmentValueKind_1', 'AIigNameFragmentsSegmentValueContent_1': 'eu.algites.lib.naming.convention.aiig_name_fragments_segment_value_content_1:AIigNameFragmentsSegmentValueContent_1'}


    __xml_scalar_type_imports__ = {'Kind': 'eu.algites.lib.naming.convention.aing_name_fragments_segment_value_kind_1:AIngNameFragmentsSegmentValueKind_1'}

    class CONST:
        """Stable key IDs and field names for this DataObject."""
        DATA_FIELD_NAME___KIND = 'Kind'
        SEMANTIC_FIELD_NAME___KIND = 'Kind'
        DATA_FIELD_NAME___CONTENT = 'Content'
        SEMANTIC_FIELD_NAME___CONTENT = 'Content'

    @AIaDataObjectFieldXmlSchema(namespace='', namespace_local_name='Kind', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Kind', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, order=0, min_item_count=1, max_item_count=1, is_empty_allowed=False)
    @abstractmethod
    def getKind(self) -> AIngNameFragmentsSegmentValueKind_1:
        """Return Canonical field Kind. (required, cardinality 1..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldXmlSchema(namespace='', namespace_local_name='Content', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Content', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, order=1, min_item_count=1, max_item_count=1, is_empty_allowed=False)
    @abstractmethod
    def getContent(self) -> AIigNameFragmentsSegmentValueContent_1:
        """Return Canonical field Content. (required, cardinality 1..1)."""
        raise NotImplementedError
