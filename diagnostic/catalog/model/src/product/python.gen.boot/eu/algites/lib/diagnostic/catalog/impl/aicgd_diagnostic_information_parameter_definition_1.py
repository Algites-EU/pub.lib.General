"""Generated SmartDataObject implementation for AIigDiagnosticInformationParameterDefinition_1."""
from __future__ import annotations
from eu.algites.lib.diagnostic.catalog.aing_diagnostic_information_parameter_type_1 import AIngDiagnosticInformationParameterType_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.diagnostic.catalog.impl.intf.aiigd_diagnostic_information_parameter_definition_1 import AIigdDiagnosticInformationParameterDefinition_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_parameter_definition_1 import AIigDiagnosticInformationParameterDefinition_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigDiagnosticInformationParameterDefinition_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationParameterDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdDiagnosticInformationParameterDefinition_1(AIcTypedSmartDataObject, AIigdDiagnosticInformationParameterDefinition_1):
    """Generated implementation; inherited fields use parent behavior."""

    def getId(self) -> str:
        return self.get_EffectiveField('Id')

    def setId(self, a_value: object) -> None:
        self.set_RawField('Id', a_value)

    def _getRaw_Id(self) -> object:
        return self.get_RawField('Id')

    def _isPresent_Id(self) -> bool:
        return self.isPresent_Field('Id')

    def _unset_Id(self) -> None:
        self.unset_Field('Id')

    def _setEmpty_Id(self) -> None:
        self.set_EmptyField('Id')

    def _isEmpty_Id(self) -> bool:
        return self.isEmpty_Field('Id')

    def getType(self) -> AIngDiagnosticInformationParameterType_1:
        return self.get_EffectiveField('Type')

    def setType(self, a_value: object) -> None:
        self.set_RawField('Type', a_value)

    def _getRaw_Type(self) -> object:
        return self.get_RawField('Type')

    def _isPresent_Type(self) -> bool:
        return self.isPresent_Field('Type')

    def _unset_Type(self) -> None:
        self.unset_Field('Type')

    def getDescription(self) -> str:
        return self.get_EffectiveField('Description')

    def setDescription(self, a_value: object) -> None:
        self.set_RawField('Description', a_value)

    def _getRaw_Description(self) -> object:
        return self.get_RawField('Description')

    def _isPresent_Description(self) -> bool:
        return self.isPresent_Field('Description')

    def _unset_Description(self) -> None:
        self.unset_Field('Description')

    def _setEmpty_Description(self) -> None:
        self.set_EmptyField('Description')

    def _isEmpty_Description(self) -> bool:
        return self.isEmpty_Field('Description')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdDiagnosticInformationParameterDefinition_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigDiagnosticInformationParameterDefinition_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getId(self) -> str:
            """Return a non-mutating read-only view of Id."""
            return self._getReadOnlyEffectiveField('Id')

        def getType(self) -> AIngDiagnosticInformationParameterType_1:
            """Return a non-mutating read-only view of Type."""
            return self._getReadOnlyEffectiveField('Type')

        def getDescription(self) -> str:
            """Return a non-mutating read-only view of Description."""
            return self._getReadOnlyEffectiveField('Description')
