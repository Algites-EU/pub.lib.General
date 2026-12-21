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
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_field_xml_schema import AIaDataObjectFieldXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_value_kind import AInXmlValueKind
from .aii_localized_text import AIiLocalizedText

if TYPE_CHECKING:
    from .aiig_localized_text_variant_1 import AIigLocalizedTextVariant_1


from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
@AIcdDataObject(description='LocalizedText')
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.text.localization.model.localized-text', schema_version=1, schema_url='https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/text/localization/model/localized-text_1.jsondef.schema.json')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.text.localization.model.localized-text', schema_version=1, schema_url='https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/text/localization/model/localized-text_1.yamldef.schema.json')
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='LocalizedText')
class AIigLocalizedText_1(AIiLocalizedText, AIiDataObject, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Contract for LocalizedText."""


    __data_object_type_imports__ = {'AIigLocalizedTextVariant_1': 'eu.algites.lib.text.localization.model.aiig_localized_text_variant_1:AIigLocalizedTextVariant_1'}


    __xml_repeated_fields__ = ('VariantsList',)

    class CONST:
        """Stable key IDs and field names for this DataObject."""
        DATA_FIELD_NAME___RESOURCE_KEY = 'ResourceKey'
        SEMANTIC_FIELD_NAME___RESOURCE_KEY = 'ResourceKey'
        DATA_FIELD_NAME___VARIANTS = 'Variants'
        SEMANTIC_FIELD_NAME___VARIANTS_LIST = 'VariantsList'

    @AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='ResourceKey', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='ResourceKey', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=0, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getResourceKey(self) -> str:
        """Return Canonical field ResourceKey. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='Variants', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Variants', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=AIiBoundedList, order=1, min_item_count=0, max_item_count=-1, is_empty_allowed=False)
    @abstractmethod
    def getVariantsList(self) -> AIiBoundedList[AIigLocalizedTextVariant_1]:
        """Return Canonical field Variants. (optional, cardinality 0..-1)."""
        raise NotImplementedError
