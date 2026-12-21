"""Generated SmartDataObject implementation for AIigNameCompositions_1."""
from __future__ import annotations
from eu.algites.lib.naming.convention.aiig_name_composition_1 import AIigNameComposition_1
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
    from eu.algites.lib.naming.convention.impl.intf.aiigd_name_composition_1 import AIigdNameComposition_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.naming.convention.impl.intf.aiigd_name_compositions_1 import AIigdNameCompositions_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.naming.convention.aiig_name_compositions_1 import AIigNameCompositions_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigNameCompositions_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameCompositions', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameCompositions', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdNameCompositions_1(AIcTypedSmartDataObject, AIigdNameCompositions_1['AIigdNameComposition_1']):
    """Generated implementation; inherited fields use parent behavior."""

    def getNameCompositionList(self) -> AIiMultiMappedList[AIigdNameComposition_1]:
        return self.get_OrCreateCollectionField('NameCompositionList', True)

    def _getRaw_NameCompositionList(self) -> AIiMultiMappedList[AIigdNameComposition_1]:
        return self.get_RawField('NameCompositionList')

    def _isPresent_NameCompositionList(self) -> bool:
        return self.isPresent_Field('NameCompositionList')

    def _unset_NameCompositionList(self) -> None:
        self.unset_Field('NameCompositionList')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdNameCompositions_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigNameCompositions_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getNameCompositionList(self) -> AIiMultiMappedList[AIigNameComposition_1]:
            """Return a non-mutating read-only view of NameCompositionList."""
            return self._getReadOnlyCollectionField('NameCompositionList', True)
