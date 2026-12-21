from __future__ import annotations
from typing import Any

from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from dataclasses import dataclass
from typing import final
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_field_json_schema import AIaDataObjectFieldJsonSchema
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_field_yaml_schema import AIaDataObjectFieldYamlSchema
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.ain_field_presence_kind import AInFieldPresenceKind
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.set.aii_multi_mapped_set import AIiMultiMappedSet
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from .aiig_name_fragments_segment_choice_1 import AIigNameFragmentsSegmentChoice_1


@final
@dataclass(frozen=True)
class AIigNameFragmentsSegmentChoiceVariantNameFragmentsSegmentValue2_1(AIigNameFragmentsSegmentChoice_1, abstract=False):
    """Exclusive canonical object variant"""
    __xml_choice_component_names__ = ('NameFragmentsSegmentValue',)
    __data_object_type_imports__ = {'AIigNameFragmentsSegmentValue_1': 'eu.algites.lib.naming.convention.aiig_name_fragments_segment_value_1:AIigNameFragmentsSegmentValue_1'}
    __xml_choice_first_qnames__ = ('NameFragmentsSegmentValue',)
    field1: AIigNameFragmentsSegmentValue_1

    def __post_init__(self) -> None:
        """Validate required fields of this exact alternative."""
        if self.field1 is None:
            raise ValueError('NameFragmentsSegmentValue' + " is required")

    @AIaDataObjectFieldXmlSchema(namespace='', namespace_local_name='NameFragmentsSegmentValue', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='NameFragmentsSegmentValue', order=0, presence=AInFieldPresenceKind.REQUIRED, allows_null=False)
    def getNameFragmentsSegmentValue(self) -> AIigNameFragmentsSegmentValue_1:
        """Return field NameFragmentsSegmentValue."""
        return self.field1
