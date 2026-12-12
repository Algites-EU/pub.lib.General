"""Generated SmartDataObject implementation for AIigLocalizedText_1."""
from __future__ import annotations
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.text.localization.model.impl.intf.aiigd_localized_text_variant_1 import AIigdLocalizedTextVariant_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.text.localization.model.impl.intf.aiigd_localized_text_1 import AIigdLocalizedText_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.text.localization.model.aiig_localized_text_1 import AIigLocalizedText_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigLocalizedText_1,))
class AIcgdLocalizedText_1(AIcSmartDataObject, AIigdLocalizedText_1['AIigdLocalizedTextVariant_1']):
    __data_object__ = AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Generated implementation; inherited fields use parent behavior."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.text.localization.model.localized-text', schema_version=1, schema_url='https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/text/localization/model/localized-text_1.jsondef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.text.localization.model.localized-text', schema_version=1, schema_url='https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/text/localization/model/localized-text_1.yamldef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')

    def getResourceKey(self):
        return self.get_EffectiveField('ResourceKey')

    def setResourceKey(self, a_value):
        self.set_RawField('ResourceKey', a_value)

    def _getRaw_ResourceKey(self):
        return self.get_RawField('ResourceKey')

    def _isPresent_ResourceKey(self):
        return self.isPresent_Field('ResourceKey')

    def _unset_ResourceKey(self):
        self.unset_Field('ResourceKey')

    def _setEmpty_ResourceKey(self):
        self.set_EmptyField('ResourceKey')

    def _isEmpty_ResourceKey(self):
        return self.isEmpty_Field('ResourceKey')

    def getVariantsList(self) -> AIiBoundedList[AIigdLocalizedTextVariant_1]:
        return self.get_OrCreateCollectionField('VariantsList', False)

    def _getRaw_VariantsList(self) -> AIiBoundedList[AIigdLocalizedTextVariant_1]:
        return self.get_RawField('VariantsList')

    def _isPresent_VariantsList(self):
        return self.isPresent_Field('VariantsList')

    def _unset_VariantsList(self):
        self.unset_Field('VariantsList')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdLocalizedText_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigLocalizedText_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getResourceKey(self):
            """Return a non-mutating read-only view of ResourceKey."""
            return self._getReadOnlyEffectiveField('ResourceKey')

        def getVariantsList(self):
            """Return a non-mutating read-only view of VariantsList."""
            return self._getReadOnlyCollectionField('VariantsList', False)
