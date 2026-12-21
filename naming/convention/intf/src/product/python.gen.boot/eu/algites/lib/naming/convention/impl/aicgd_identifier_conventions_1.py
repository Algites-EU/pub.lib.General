"""Generated SmartDataObject implementation for AIigIdentifierConventions_1."""
from __future__ import annotations
from eu.algites.lib.naming.convention.aiig_identifier_convention_1 import AIigIdentifierConvention_1
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
    from eu.algites.lib.naming.convention.impl.intf.aiigd_identifier_convention_1 import AIigdIdentifierConvention_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.naming.convention.impl.intf.aiigd_identifier_conventions_1 import AIigdIdentifierConventions_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.naming.convention.aiig_identifier_conventions_1 import AIigIdentifierConventions_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigIdentifierConventions_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConventions', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/IdentifierConventions', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdIdentifierConventions_1(AIcTypedSmartDataObject, AIigdIdentifierConventions_1['AIigdIdentifierConvention_1']):
    """Generated implementation; inherited fields use parent behavior."""

    def getIdentifierConventionList(self) -> AIiMultiMappedList[AIigdIdentifierConvention_1]:
        return self.get_OrCreateCollectionField('IdentifierConventionList', True)

    def _getRaw_IdentifierConventionList(self) -> AIiMultiMappedList[AIigdIdentifierConvention_1]:
        return self.get_RawField('IdentifierConventionList')

    def _isPresent_IdentifierConventionList(self) -> bool:
        return self.isPresent_Field('IdentifierConventionList')

    def _unset_IdentifierConventionList(self) -> None:
        self.unset_Field('IdentifierConventionList')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdIdentifierConventions_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigIdentifierConventions_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getIdentifierConventionList(self) -> AIiMultiMappedList[AIigIdentifierConvention_1]:
            """Return a non-mutating read-only view of IdentifierConventionList."""
            return self._getReadOnlyCollectionField('IdentifierConventionList', True)
