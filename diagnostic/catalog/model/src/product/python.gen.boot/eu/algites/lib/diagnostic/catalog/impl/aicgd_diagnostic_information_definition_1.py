"""Generated SmartDataObject implementation for AIigDiagnosticInformationDefinition_1."""
from __future__ import annotations
from eu.algites.lib.common.techbase.scalar.aic_uri import AIcUri
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_parameter_definition_1 import AIigDiagnosticInformationParameterDefinition_1
from eu.algites.lib.diagnostic.catalog.aing_lifecycle_status_1 import AIngLifecycleStatus_1
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.diagnostic.catalog.impl.intf.aiigd_diagnostic_information_parameter_definition_1 import AIigdDiagnosticInformationParameterDefinition_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.diagnostic.catalog.impl.intf.aiigd_diagnostic_information_definition_1 import AIigdDiagnosticInformationDefinition_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_definition_1 import AIigDiagnosticInformationDefinition_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigDiagnosticInformationDefinition_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdDiagnosticInformationDefinition_1(AIcTypedSmartDataObject, AIigdDiagnosticInformationDefinition_1['AIigdDiagnosticInformationParameterDefinition_1']):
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

    def getMessage(self) -> str:
        return self.get_EffectiveField('Message')

    def setMessage(self, a_value: object) -> None:
        self.set_RawField('Message', a_value)

    def _getRaw_Message(self) -> object:
        return self.get_RawField('Message')

    def _isPresent_Message(self) -> bool:
        return self.isPresent_Field('Message')

    def _unset_Message(self) -> None:
        self.unset_Field('Message')

    def _setEmpty_Message(self) -> None:
        self.set_EmptyField('Message')

    def _isEmpty_Message(self) -> bool:
        return self.isEmpty_Field('Message')

    def getHint(self) -> str:
        return self.get_EffectiveField('Hint')

    def setHint(self, a_value: object) -> None:
        self.set_RawField('Hint', a_value)

    def _getRaw_Hint(self) -> object:
        return self.get_RawField('Hint')

    def _isPresent_Hint(self) -> bool:
        return self.isPresent_Field('Hint')

    def _unset_Hint(self) -> None:
        self.unset_Field('Hint')

    def _setEmpty_Hint(self) -> None:
        self.set_EmptyField('Hint')

    def _isEmpty_Hint(self) -> bool:
        return self.isEmpty_Field('Hint')

    def getParametersList(self) -> AIiBoundedList[AIigdDiagnosticInformationParameterDefinition_1]:
        return self.get_OrCreateCollectionField('ParametersList', False)

    def _getRaw_ParametersList(self) -> AIiBoundedList[AIigdDiagnosticInformationParameterDefinition_1]:
        return self.get_RawField('ParametersList')

    def _isPresent_ParametersList(self) -> bool:
        return self.isPresent_Field('ParametersList')

    def _unset_ParametersList(self) -> None:
        self.unset_Field('ParametersList')

    def getDocumentationUrl(self) -> AIcUri:
        return self.get_EffectiveField('DocumentationUrl')

    def setDocumentationUrl(self, a_value: object) -> None:
        self.set_RawField('DocumentationUrl', a_value)

    def _getRaw_DocumentationUrl(self) -> object:
        return self.get_RawField('DocumentationUrl')

    def _isPresent_DocumentationUrl(self) -> bool:
        return self.isPresent_Field('DocumentationUrl')

    def _unset_DocumentationUrl(self) -> None:
        self.unset_Field('DocumentationUrl')

    def _setEmpty_DocumentationUrl(self) -> None:
        self.set_EmptyField('DocumentationUrl')

    def _isEmpty_DocumentationUrl(self) -> bool:
        return self.isEmpty_Field('DocumentationUrl')

    def getLifecycleStatus(self) -> AIngLifecycleStatus_1:
        return self.get_EffectiveField('LifecycleStatus')

    def setLifecycleStatus(self, a_value: object) -> None:
        self.set_RawField('LifecycleStatus', a_value)

    def _getRaw_LifecycleStatus(self) -> object:
        return self.get_RawField('LifecycleStatus')

    def _isPresent_LifecycleStatus(self) -> bool:
        return self.isPresent_Field('LifecycleStatus')

    def _unset_LifecycleStatus(self) -> None:
        self.unset_Field('LifecycleStatus')

    def getIntroducedInVersion(self) -> str:
        return self.get_EffectiveField('IntroducedInVersion')

    def setIntroducedInVersion(self, a_value: object) -> None:
        self.set_RawField('IntroducedInVersion', a_value)

    def _getRaw_IntroducedInVersion(self) -> object:
        return self.get_RawField('IntroducedInVersion')

    def _isPresent_IntroducedInVersion(self) -> bool:
        return self.isPresent_Field('IntroducedInVersion')

    def _unset_IntroducedInVersion(self) -> None:
        self.unset_Field('IntroducedInVersion')

    def _setEmpty_IntroducedInVersion(self) -> None:
        self.set_EmptyField('IntroducedInVersion')

    def _isEmpty_IntroducedInVersion(self) -> bool:
        return self.isEmpty_Field('IntroducedInVersion')

    def getDeprecatedInVersion(self) -> str:
        return self.get_EffectiveField('DeprecatedInVersion')

    def setDeprecatedInVersion(self, a_value: object) -> None:
        self.set_RawField('DeprecatedInVersion', a_value)

    def _getRaw_DeprecatedInVersion(self) -> object:
        return self.get_RawField('DeprecatedInVersion')

    def _isPresent_DeprecatedInVersion(self) -> bool:
        return self.isPresent_Field('DeprecatedInVersion')

    def _unset_DeprecatedInVersion(self) -> None:
        self.unset_Field('DeprecatedInVersion')

    def _setEmpty_DeprecatedInVersion(self) -> None:
        self.set_EmptyField('DeprecatedInVersion')

    def _isEmpty_DeprecatedInVersion(self) -> bool:
        return self.isEmpty_Field('DeprecatedInVersion')

    def getRetiredInVersion(self) -> str:
        return self.get_EffectiveField('RetiredInVersion')

    def setRetiredInVersion(self, a_value: object) -> None:
        self.set_RawField('RetiredInVersion', a_value)

    def _getRaw_RetiredInVersion(self) -> object:
        return self.get_RawField('RetiredInVersion')

    def _isPresent_RetiredInVersion(self) -> bool:
        return self.isPresent_Field('RetiredInVersion')

    def _unset_RetiredInVersion(self) -> None:
        self.unset_Field('RetiredInVersion')

    def _setEmpty_RetiredInVersion(self) -> None:
        self.set_EmptyField('RetiredInVersion')

    def _isEmpty_RetiredInVersion(self) -> bool:
        return self.isEmpty_Field('RetiredInVersion')

    def getNotice(self) -> str:
        return self.get_EffectiveField('Notice')

    def setNotice(self, a_value: object) -> None:
        self.set_RawField('Notice', a_value)

    def _getRaw_Notice(self) -> object:
        return self.get_RawField('Notice')

    def _isPresent_Notice(self) -> bool:
        return self.isPresent_Field('Notice')

    def _unset_Notice(self) -> None:
        self.unset_Field('Notice')

    def _setEmpty_Notice(self) -> None:
        self.set_EmptyField('Notice')

    def _isEmpty_Notice(self) -> bool:
        return self.isEmpty_Field('Notice')

    def getReplacedByDefinitionIdsList(self) -> AIiBoundedList[str]:
        return self.get_OrCreateCollectionField('ReplacedByDefinitionIdsList', False)

    def _getRaw_ReplacedByDefinitionIdsList(self) -> object:
        return self.get_RawField('ReplacedByDefinitionIdsList')

    def _isPresent_ReplacedByDefinitionIdsList(self) -> bool:
        return self.isPresent_Field('ReplacedByDefinitionIdsList')

    def _unset_ReplacedByDefinitionIdsList(self) -> None:
        self.unset_Field('ReplacedByDefinitionIdsList')

    def getSymbolicName(self) -> str:
        return self.get_EffectiveField('SymbolicName')

    def setSymbolicName(self, a_value: object) -> None:
        self.set_RawField('SymbolicName', a_value)

    def _getRaw_SymbolicName(self) -> object:
        return self.get_RawField('SymbolicName')

    def _isPresent_SymbolicName(self) -> bool:
        return self.isPresent_Field('SymbolicName')

    def _unset_SymbolicName(self) -> None:
        self.unset_Field('SymbolicName')

    def _setEmpty_SymbolicName(self) -> None:
        self.set_EmptyField('SymbolicName')

    def _isEmpty_SymbolicName(self) -> bool:
        return self.isEmpty_Field('SymbolicName')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdDiagnosticInformationDefinition_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigDiagnosticInformationDefinition_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getId(self) -> str:
            """Return a non-mutating read-only view of Id."""
            return self._getReadOnlyEffectiveField('Id')

        def getMessage(self) -> str:
            """Return a non-mutating read-only view of Message."""
            return self._getReadOnlyEffectiveField('Message')

        def getHint(self) -> str:
            """Return a non-mutating read-only view of Hint."""
            return self._getReadOnlyEffectiveField('Hint')

        def getParametersList(self) -> AIiBoundedList[AIigDiagnosticInformationParameterDefinition_1]:
            """Return a non-mutating read-only view of ParametersList."""
            return self._getReadOnlyCollectionField('ParametersList', False)

        def getDocumentationUrl(self) -> AIcUri:
            """Return a non-mutating read-only view of DocumentationUrl."""
            return self._getReadOnlyEffectiveField('DocumentationUrl')

        def getLifecycleStatus(self) -> AIngLifecycleStatus_1:
            """Return a non-mutating read-only view of LifecycleStatus."""
            return self._getReadOnlyEffectiveField('LifecycleStatus')

        def getIntroducedInVersion(self) -> str:
            """Return a non-mutating read-only view of IntroducedInVersion."""
            return self._getReadOnlyEffectiveField('IntroducedInVersion')

        def getDeprecatedInVersion(self) -> str:
            """Return a non-mutating read-only view of DeprecatedInVersion."""
            return self._getReadOnlyEffectiveField('DeprecatedInVersion')

        def getRetiredInVersion(self) -> str:
            """Return a non-mutating read-only view of RetiredInVersion."""
            return self._getReadOnlyEffectiveField('RetiredInVersion')

        def getNotice(self) -> str:
            """Return a non-mutating read-only view of Notice."""
            return self._getReadOnlyEffectiveField('Notice')

        def getReplacedByDefinitionIdsList(self) -> AIiBoundedList[str]:
            """Return a non-mutating read-only view of ReplacedByDefinitionIdsList."""
            return self._getReadOnlyCollectionField('ReplacedByDefinitionIdsList', False)

        def getSymbolicName(self) -> str:
            """Return a non-mutating read-only view of SymbolicName."""
            return self._getReadOnlyEffectiveField('SymbolicName')
