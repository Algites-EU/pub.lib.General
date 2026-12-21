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
from .aii_localized_text_variant import AIiLocalizedTextVariant


from eu.algites.lib.data.dataobject.aia_data_object_field_object_constraints import AIaDataObjectFieldObjectConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_list_constraints import AIaDataObjectFieldListConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_numeric_constraints import AIaDataObjectFieldNumericConstraints
from eu.algites.lib.data.dataobject.aia_data_object_field_string_constraints import AIaDataObjectFieldStringConstraints
from eu.algites.lib.data.dataobject.xmldefs.aia_data_object_xml_schema import AIaDataObjectXmlSchema
from eu.algites.lib.data.dataobject.xmldefs.ain_xml_object_definition_kind import AInXmlObjectDefinitionKind
@AIcdDataObject(description='LocalizedTextVariant')
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant', schema_version=1)
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant', schema_version=1)
@AIaDataObjectXmlSchema(definition_kind=AInXmlObjectDefinitionKind.TYPE, namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='LocalizedTextVariant')
class AIigLocalizedTextVariant_1(AIiLocalizedTextVariant, AIiDataObject, metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Contract for LocalizedTextVariant."""



    class CONST:
        """Stable key IDs and field names for this DataObject."""
        DATA_FIELD_NAME___LANGUAGE = 'Language'
        SEMANTIC_FIELD_NAME___LANGUAGE = 'Language'
        DATA_FIELD_NAME___TEXT = 'Text'
        SEMANTIC_FIELD_NAME___TEXT = 'Text'

    @AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='Language', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Language', presence=AInFieldPresenceKind.ALLOWED, allows_null=False, expected_type=str, order=0, min_item_count=0, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getLanguage(self) -> str:
        """Return Canonical field Language. (optional, cardinality 0..1)."""
        raise NotImplementedError

    @AIaDataObjectFieldXmlSchema(namespace='https://defs.dev.algites.eu/api/xmldefs/eu/algites/lib/text/localization/model/localized-text_1.xsd', namespace_local_name='Text', value_kind=AInXmlValueKind.ELEMENT)
    @AIaDataObjectField(dataFieldName='Text', presence=AInFieldPresenceKind.REQUIRED, allows_null=False, expected_type=str, order=1, min_item_count=1, max_item_count=1, is_empty_allowed=True)
    @abstractmethod
    def getText(self) -> str:
        """Return Canonical field Text. (required, cardinality 1..1)."""
        raise NotImplementedError

