"""Generated mutable contract for AIigLocalizedText_1."""
from __future__ import annotations
from typing import TypeVar, Generic
from abc import abstractmethod
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.text.localization.model.impl.intf.aiigd_localized_text_variant_1 import AIigdLocalizedTextVariant_1
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.common.object.props.labels.aia_field_label import AIaFieldLabel
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.text.localization.model.aiig_localized_text_1 import AIigLocalizedText_1
from eu.algites.lib.data.smartdataobject.aii_smart_data_object import AIiSmartDataObject

TVariantsListItem = TypeVar('TVariantsListItem', bound='AIigdLocalizedTextVariant_1')


class AIigdLocalizedText_1(AIigLocalizedText_1, AIiSmartDataObject, Generic[TVariantsListItem]):
    __data_object__ = AIcdDataObject(title='', description='LocalizedText', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Presence-aware setters, raw getters and unsetters."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.text.localization.model.localized-text', schema_version=1, schema_url='https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/text/localization/model/localized-text_1.jsondef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.text.localization.model.localized-text', schema_version=1, schema_url='https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/text/localization/model/localized-text_1.yamldef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __xml_schema__ = AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='LocalizedText')
    __xml_schema_fields__ = {
        'ResourceKey': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='ResourceKey', value_kind=AInXmlValueKind.ELEMENT),
        'VariantsList': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='Variants', value_kind=AInXmlValueKind.ELEMENT),
    }
    __field_labels__ = {**getattr(AIigLocalizedText_1, '__field_labels__', {}),
        'ResourceKey': AIaFieldLabel(label='Resource key', roleCode='field.name', labels=()),
        'VariantsList': AIaFieldLabel(label='Variants list', roleCode='field.name', labels=()),
    }

    @abstractmethod
    def setResourceKey(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_ResourceKey(self) -> object: ...

    @abstractmethod
    def _isPresent_ResourceKey(self) -> bool: ...

    @abstractmethod
    def _unset_ResourceKey(self) -> None: ...

    @abstractmethod
    def _setEmpty_ResourceKey(self) -> None: ...

    @abstractmethod
    def _isEmpty_ResourceKey(self) -> bool: ...

    @abstractmethod
    def getVariantsList(self) -> AIiBoundedList[TVariantsListItem]: ...

    @abstractmethod
    def _getRaw_VariantsList(self) -> AIiBoundedList[TVariantsListItem]: ...

    @abstractmethod
    def _isPresent_VariantsList(self) -> bool: ...

    @abstractmethod
    def _unset_VariantsList(self) -> None: ...
