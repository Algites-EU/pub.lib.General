"""Generated SmartDataObject implementation for AIigDiagnosticInformationDefinition_1."""
from __future__ import annotations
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
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_information_definition_1 import AIigDiagnosticInformationDefinition_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigDiagnosticInformationDefinition_1,))
class AIcgdDiagnosticInformationDefinition_1(AIcSmartDataObject, AIigdDiagnosticInformationDefinition_1['AIigdDiagnosticInformationParameterDefinition_1']):
    __data_object__ = AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Generated implementation; inherited fields use parent behavior."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog#/$defs/DiagnosticInformationDefinition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')

    def getId(self):
        return self.get_EffectiveField('Id')

    def setId(self, a_value):
        self.set_RawField('Id', a_value)

    def _getRaw_Id(self):
        return self.get_RawField('Id')

    def _isPresent_Id(self):
        return self.isPresent_Field('Id')

    def _unset_Id(self):
        self.unset_Field('Id')

    def _setEmpty_Id(self):
        self.set_EmptyField('Id')

    def _isEmpty_Id(self):
        return self.isEmpty_Field('Id')

    def getMessage(self):
        return self.get_EffectiveField('Message')

    def setMessage(self, a_value):
        self.set_RawField('Message', a_value)

    def _getRaw_Message(self):
        return self.get_RawField('Message')

    def _isPresent_Message(self):
        return self.isPresent_Field('Message')

    def _unset_Message(self):
        self.unset_Field('Message')

    def _setEmpty_Message(self):
        self.set_EmptyField('Message')

    def _isEmpty_Message(self):
        return self.isEmpty_Field('Message')

    def getHint(self):
        return self.get_EffectiveField('Hint')

    def setHint(self, a_value):
        self.set_RawField('Hint', a_value)

    def _getRaw_Hint(self):
        return self.get_RawField('Hint')

    def _isPresent_Hint(self):
        return self.isPresent_Field('Hint')

    def _unset_Hint(self):
        self.unset_Field('Hint')

    def _setEmpty_Hint(self):
        self.set_EmptyField('Hint')

    def _isEmpty_Hint(self):
        return self.isEmpty_Field('Hint')

    def getParametersList(self) -> AIiBoundedList[AIigdDiagnosticInformationParameterDefinition_1]:
        return self.get_OrCreateCollectionField('ParametersList', False)

    def _getRaw_ParametersList(self) -> AIiBoundedList[AIigdDiagnosticInformationParameterDefinition_1]:
        return self.get_RawField('ParametersList')

    def _isPresent_ParametersList(self):
        return self.isPresent_Field('ParametersList')

    def _unset_ParametersList(self):
        self.unset_Field('ParametersList')

    def getDocumentationUrl(self):
        return self.get_EffectiveField('DocumentationUrl')

    def setDocumentationUrl(self, a_value):
        self.set_RawField('DocumentationUrl', a_value)

    def _getRaw_DocumentationUrl(self):
        return self.get_RawField('DocumentationUrl')

    def _isPresent_DocumentationUrl(self):
        return self.isPresent_Field('DocumentationUrl')

    def _unset_DocumentationUrl(self):
        self.unset_Field('DocumentationUrl')

    def _setEmpty_DocumentationUrl(self):
        self.set_EmptyField('DocumentationUrl')

    def _isEmpty_DocumentationUrl(self):
        return self.isEmpty_Field('DocumentationUrl')

    def getLifecycleStatus(self):
        return self.get_EffectiveField('LifecycleStatus')

    def setLifecycleStatus(self, a_value):
        self.set_RawField('LifecycleStatus', a_value)

    def _getRaw_LifecycleStatus(self):
        return self.get_RawField('LifecycleStatus')

    def _isPresent_LifecycleStatus(self):
        return self.isPresent_Field('LifecycleStatus')

    def _unset_LifecycleStatus(self):
        self.unset_Field('LifecycleStatus')

    def getIntroducedInVersion(self):
        return self.get_EffectiveField('IntroducedInVersion')

    def setIntroducedInVersion(self, a_value):
        self.set_RawField('IntroducedInVersion', a_value)

    def _getRaw_IntroducedInVersion(self):
        return self.get_RawField('IntroducedInVersion')

    def _isPresent_IntroducedInVersion(self):
        return self.isPresent_Field('IntroducedInVersion')

    def _unset_IntroducedInVersion(self):
        self.unset_Field('IntroducedInVersion')

    def _setEmpty_IntroducedInVersion(self):
        self.set_EmptyField('IntroducedInVersion')

    def _isEmpty_IntroducedInVersion(self):
        return self.isEmpty_Field('IntroducedInVersion')

    def getDeprecatedInVersion(self):
        return self.get_EffectiveField('DeprecatedInVersion')

    def setDeprecatedInVersion(self, a_value):
        self.set_RawField('DeprecatedInVersion', a_value)

    def _getRaw_DeprecatedInVersion(self):
        return self.get_RawField('DeprecatedInVersion')

    def _isPresent_DeprecatedInVersion(self):
        return self.isPresent_Field('DeprecatedInVersion')

    def _unset_DeprecatedInVersion(self):
        self.unset_Field('DeprecatedInVersion')

    def _setEmpty_DeprecatedInVersion(self):
        self.set_EmptyField('DeprecatedInVersion')

    def _isEmpty_DeprecatedInVersion(self):
        return self.isEmpty_Field('DeprecatedInVersion')

    def getRetiredInVersion(self):
        return self.get_EffectiveField('RetiredInVersion')

    def setRetiredInVersion(self, a_value):
        self.set_RawField('RetiredInVersion', a_value)

    def _getRaw_RetiredInVersion(self):
        return self.get_RawField('RetiredInVersion')

    def _isPresent_RetiredInVersion(self):
        return self.isPresent_Field('RetiredInVersion')

    def _unset_RetiredInVersion(self):
        self.unset_Field('RetiredInVersion')

    def _setEmpty_RetiredInVersion(self):
        self.set_EmptyField('RetiredInVersion')

    def _isEmpty_RetiredInVersion(self):
        return self.isEmpty_Field('RetiredInVersion')

    def getNotice(self):
        return self.get_EffectiveField('Notice')

    def setNotice(self, a_value):
        self.set_RawField('Notice', a_value)

    def _getRaw_Notice(self):
        return self.get_RawField('Notice')

    def _isPresent_Notice(self):
        return self.isPresent_Field('Notice')

    def _unset_Notice(self):
        self.unset_Field('Notice')

    def _setEmpty_Notice(self):
        self.set_EmptyField('Notice')

    def _isEmpty_Notice(self):
        return self.isEmpty_Field('Notice')

    def getReplacedByDefinitionIdsList(self):
        return self.get_OrCreateCollectionField('ReplacedByDefinitionIdsList', False)

    def _getRaw_ReplacedByDefinitionIdsList(self):
        return self.get_RawField('ReplacedByDefinitionIdsList')

    def _isPresent_ReplacedByDefinitionIdsList(self):
        return self.isPresent_Field('ReplacedByDefinitionIdsList')

    def _unset_ReplacedByDefinitionIdsList(self):
        self.unset_Field('ReplacedByDefinitionIdsList')

    def getSymbolicName(self):
        return self.get_EffectiveField('SymbolicName')

    def setSymbolicName(self, a_value):
        self.set_RawField('SymbolicName', a_value)

    def _getRaw_SymbolicName(self):
        return self.get_RawField('SymbolicName')

    def _isPresent_SymbolicName(self):
        return self.isPresent_Field('SymbolicName')

    def _unset_SymbolicName(self):
        self.unset_Field('SymbolicName')

    def _setEmpty_SymbolicName(self):
        self.set_EmptyField('SymbolicName')

    def _isEmpty_SymbolicName(self):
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

        def getId(self):
            """Return a non-mutating read-only view of Id."""
            return self._getReadOnlyEffectiveField('Id')

        def getMessage(self):
            """Return a non-mutating read-only view of Message."""
            return self._getReadOnlyEffectiveField('Message')

        def getHint(self):
            """Return a non-mutating read-only view of Hint."""
            return self._getReadOnlyEffectiveField('Hint')

        def getParametersList(self):
            """Return a non-mutating read-only view of ParametersList."""
            return self._getReadOnlyCollectionField('ParametersList', False)

        def getDocumentationUrl(self):
            """Return a non-mutating read-only view of DocumentationUrl."""
            return self._getReadOnlyEffectiveField('DocumentationUrl')

        def getLifecycleStatus(self):
            """Return a non-mutating read-only view of LifecycleStatus."""
            return self._getReadOnlyEffectiveField('LifecycleStatus')

        def getIntroducedInVersion(self):
            """Return a non-mutating read-only view of IntroducedInVersion."""
            return self._getReadOnlyEffectiveField('IntroducedInVersion')

        def getDeprecatedInVersion(self):
            """Return a non-mutating read-only view of DeprecatedInVersion."""
            return self._getReadOnlyEffectiveField('DeprecatedInVersion')

        def getRetiredInVersion(self):
            """Return a non-mutating read-only view of RetiredInVersion."""
            return self._getReadOnlyEffectiveField('RetiredInVersion')

        def getNotice(self):
            """Return a non-mutating read-only view of Notice."""
            return self._getReadOnlyEffectiveField('Notice')

        def getReplacedByDefinitionIdsList(self):
            """Return a non-mutating read-only view of ReplacedByDefinitionIdsList."""
            return self._getReadOnlyCollectionField('ReplacedByDefinitionIdsList', False)

        def getSymbolicName(self):
            """Return a non-mutating read-only view of SymbolicName."""
            return self._getReadOnlyEffectiveField('SymbolicName')
