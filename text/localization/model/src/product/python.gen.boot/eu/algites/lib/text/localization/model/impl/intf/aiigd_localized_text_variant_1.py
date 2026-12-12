"""Generated mutable contract for AIigLocalizedTextVariant_1."""
from __future__ import annotations
from abc import abstractmethod
from eu.algites.lib.text.localization.model.aiig_localized_text_variant_1 import AIigLocalizedTextVariant_1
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


class AIigdLocalizedTextVariant_1(AIigLocalizedTextVariant_1, AIiSmartDataObject):
    __data_object__ = AIcdDataObject(title='', description='LocalizedTextVariant', setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Presence-aware setters, raw getters and unsetters."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __xml_schema__ = AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='LocalizedTextVariant')
    __xml_schema_fields__ = {
        'Language': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='Language', value_kind=AInXmlValueKind.ELEMENT),
        'Text': AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='Text', value_kind=AInXmlValueKind.ELEMENT),
    }
    __field_labels__ = {**getattr(AIigLocalizedTextVariant_1, '__field_labels__', {}),
        'Language': AIaFieldLabel(label='Language', roleCode='field.name', labels=()),
        'Text': AIaFieldLabel(label='Text', roleCode='field.name', labels=()),
    }

    @abstractmethod
    def setLanguage(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Language(self) -> object: ...

    @abstractmethod
    def _isPresent_Language(self) -> bool: ...

    @abstractmethod
    def _unset_Language(self) -> None: ...

    @abstractmethod
    def _setEmpty_Language(self) -> None: ...

    @abstractmethod
    def _isEmpty_Language(self) -> bool: ...

    @abstractmethod
    def setText(self, a_value: object) -> None: ...

    @abstractmethod
    def _getRaw_Text(self) -> object: ...

    @abstractmethod
    def _isPresent_Text(self) -> bool: ...

    @abstractmethod
    def _unset_Text(self) -> None: ...

    @abstractmethod
    def _setEmpty_Text(self) -> None: ...

    @abstractmethod
    def _isEmpty_Text(self) -> bool: ...
