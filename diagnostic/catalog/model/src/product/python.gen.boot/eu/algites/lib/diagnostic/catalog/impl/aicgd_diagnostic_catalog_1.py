"""Generated SmartDataObject implementation for AIigDiagnosticCatalog_1."""
from __future__ import annotations
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.diagnostic.catalog.impl.intf.aiigd_diagnostic_information_definition_1 import AIigdDiagnosticInformationDefinition_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.diagnostic.catalog.impl.intf.aiigd_diagnostic_catalog_1 import AIigdDiagnosticCatalog_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object import AIcSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.diagnostic.catalog.aiig_diagnostic_catalog_1 import AIigDiagnosticCatalog_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigDiagnosticCatalog_1,))
class AIcgdDiagnosticCatalog_1(AIcSmartDataObject, AIigdDiagnosticCatalog_1['AIigdDiagnosticInformationDefinition_1']):
    __data_object__ = AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
    """Generated implementation; inherited fields use parent behavior."""
    __json_schema__ = AIaDataObjectJsonSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog', schema_version=1, schema_url='https://defs.dev.algites.eu/api/jsondefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.jsondef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
    __yaml_schema__ = AIaDataObjectYamlSchema(schema_id='eu.algites.lib.diagnostic.catalog.diagnostic-catalog', schema_version=1, schema_url='https://defs.dev.algites.eu/api/yamldefs/eu/algites/lib/diagnostic/catalog/diagnostic-catalog_1.yamldef.schema.json', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')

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

    def getDefinitionsList(self) -> AIiBoundedList[AIigdDiagnosticInformationDefinition_1]:
        return self.get_OrCreateCollectionField('DefinitionsList', False)

    def _getRaw_DefinitionsList(self) -> AIiBoundedList[AIigdDiagnosticInformationDefinition_1]:
        return self.get_RawField('DefinitionsList')

    def _isPresent_DefinitionsList(self):
        return self.isPresent_Field('DefinitionsList')

    def _unset_DefinitionsList(self):
        self.unset_Field('DefinitionsList')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdDiagnosticCatalog_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigDiagnosticCatalog_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getId(self):
            """Return a non-mutating read-only view of Id."""
            return self._getReadOnlyEffectiveField('Id')

        def getDefinitionsList(self):
            """Return a non-mutating read-only view of DefinitionsList."""
            return self._getReadOnlyCollectionField('DefinitionsList', False)
