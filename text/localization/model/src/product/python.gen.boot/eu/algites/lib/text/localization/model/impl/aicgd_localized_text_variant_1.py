"""Generated SmartDataObject implementation for AIigLocalizedTextVariant_1."""
from __future__ import annotations
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.text.localization.model.impl.intf.aiigd_localized_text_variant_1 import AIigdLocalizedTextVariant_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.text.localization.model.aiig_localized_text_variant_1 import AIigLocalizedTextVariant_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigLocalizedTextVariant_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.text.localization.model.localized-text#/$defs/LocalizedTextVariant', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdLocalizedTextVariant_1(AIcTypedSmartDataObject, AIigdLocalizedTextVariant_1):
    """Generated implementation; inherited fields use parent behavior."""

    def getLanguage(self) -> str:
        return self.get_EffectiveField('Language')

    def setLanguage(self, a_value: object) -> None:
        self.set_RawField('Language', a_value)

    def _getRaw_Language(self) -> object:
        return self.get_RawField('Language')

    def _isPresent_Language(self) -> bool:
        return self.isPresent_Field('Language')

    def _unset_Language(self) -> None:
        self.unset_Field('Language')

    def _setEmpty_Language(self) -> None:
        self.set_EmptyField('Language')

    def _isEmpty_Language(self) -> bool:
        return self.isEmpty_Field('Language')

    def getText(self) -> str:
        return self.get_EffectiveField('Text')

    def setText(self, a_value: object) -> None:
        self.set_RawField('Text', a_value)

    def _getRaw_Text(self) -> object:
        return self.get_RawField('Text')

    def _isPresent_Text(self) -> bool:
        return self.isPresent_Field('Text')

    def _unset_Text(self) -> None:
        self.unset_Field('Text')

    def _setEmpty_Text(self) -> None:
        self.set_EmptyField('Text')

    def _isEmpty_Text(self) -> bool:
        return self.isEmpty_Field('Text')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdLocalizedTextVariant_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigLocalizedTextVariant_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getLanguage(self) -> str:
            """Return a non-mutating read-only view of Language."""
            return self._getReadOnlyEffectiveField('Language')

        def getText(self) -> str:
            """Return a non-mutating read-only view of Text."""
            return self._getReadOnlyEffectiveField('Text')
