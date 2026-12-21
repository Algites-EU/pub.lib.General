"""Generated SmartDataObject implementation for AIigIdentifierConvention_1."""
from __future__ import annotations
from eu.algites.lib.naming.convention.aing_identifier_conversion_style_1 import AIngIdentifierConversionStyle_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.naming.convention.impl.intf.aiigd_identifier_convention_1 import AIigdIdentifierConvention_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.naming.convention.aiig_identifier_convention_1 import AIigIdentifierConvention_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigIdentifierConvention_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConvention', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdIdentifierConvention_1(AIcTypedSmartDataObject, AIigdIdentifierConvention_1):
    """Generated implementation; inherited fields use parent behavior."""

    def getRegexp(self) -> str:
        return self.get_EffectiveField('Regexp')

    def setRegexp(self, a_value: object) -> None:
        self.set_RawField('Regexp', a_value)

    def _getRaw_Regexp(self) -> object:
        return self.get_RawField('Regexp')

    def _isPresent_Regexp(self) -> bool:
        return self.isPresent_Field('Regexp')

    def _unset_Regexp(self) -> None:
        self.unset_Field('Regexp')

    def _setEmpty_Regexp(self) -> None:
        self.set_EmptyField('Regexp')

    def _isEmpty_Regexp(self) -> bool:
        return self.isEmpty_Field('Regexp')

    def getConversionStyle(self) -> AIngIdentifierConversionStyle_1:
        return self.get_EffectiveField('ConversionStyle')

    def setConversionStyle(self, a_value: object) -> None:
        self.set_RawField('ConversionStyle', a_value)

    def _getRaw_ConversionStyle(self) -> object:
        return self.get_RawField('ConversionStyle')

    def _isPresent_ConversionStyle(self) -> bool:
        return self.isPresent_Field('ConversionStyle')

    def _unset_ConversionStyle(self) -> None:
        self.unset_Field('ConversionStyle')

    def getName(self) -> str:
        return self.get_EffectiveField('Name')

    def setName(self, a_value: object) -> None:
        self.set_RawField('Name', a_value)

    def _getRaw_Name(self) -> object:
        return self.get_RawField('Name')

    def _isPresent_Name(self) -> bool:
        return self.isPresent_Field('Name')

    def _unset_Name(self) -> None:
        self.unset_Field('Name')

    def _setEmpty_Name(self) -> None:
        self.set_EmptyField('Name')

    def _isEmpty_Name(self) -> bool:
        return self.isEmpty_Field('Name')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdIdentifierConvention_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigIdentifierConvention_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getRegexp(self) -> str:
            """Return a non-mutating read-only view of Regexp."""
            return self._getReadOnlyEffectiveField('Regexp')

        def getConversionStyle(self) -> AIngIdentifierConversionStyle_1:
            """Return a non-mutating read-only view of ConversionStyle."""
            return self._getReadOnlyEffectiveField('ConversionStyle')

        def getName(self) -> str:
            """Return a non-mutating read-only view of Name."""
            return self._getReadOnlyEffectiveField('Name')
