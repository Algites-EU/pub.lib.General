"""Generated mutable contract for AIigNameComposition_1."""
from __future__ import annotations
from abc import abstractmethod
from eu.algites.lib.naming.convention.aiig_name_composition_1 import AIigNameComposition_1
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.naming.convention.aiig_name_fragments_segment_choice_1 import AIigNameFragmentsSegmentChoice_1
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.aii_typed_smart_data_object import AIiTypedSmartDataObject


@AIcdDataObject(title='', description='NameComposition', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/naming/convention/common-naming-conventions_1.xsd', namespace_local_name='NameComposition')
class AIigdNameComposition_1(AIigNameComposition_1, AIiTypedSmartDataObject, abstract=True):
    """Presence-aware setters, raw getters and unsetters."""
    __field_labels__ = {**getattr(AIigNameComposition_1, '__field_labels__', {}),
        'SegmentsList': AIaFieldLabel(label='Segments list', roleCode='field.name', labels=()),
        'NameCompositionId': AIaFieldLabel(label='NameCompositionId', roleCode='field.name', labels=()),
    }

    @abstractmethod
    def getSegmentsList(self) -> AIiBoundedList[AIigNameFragmentsSegmentChoice_1]: ...

    @abstractmethod
    def _getRaw_SegmentsList(self) -> AIiBoundedList[AIigNameFragmentsSegmentChoice_1]: ...

    @abstractmethod
    def _isPresent_SegmentsList(self) -> bool: ...

    @abstractmethod
    def _unset_SegmentsList(self) -> None: ...

    @abstractmethod
    def setNameCompositionId(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_NameCompositionId(self) -> object: ...

    @abstractmethod
    def _isPresent_NameCompositionId(self) -> bool: ...

    @abstractmethod
    def _unset_NameCompositionId(self) -> None: ...

    @abstractmethod
    def _setEmpty_NameCompositionId(self) -> None: ...

    @abstractmethod
    def _isEmpty_NameCompositionId(self) -> bool: ...
