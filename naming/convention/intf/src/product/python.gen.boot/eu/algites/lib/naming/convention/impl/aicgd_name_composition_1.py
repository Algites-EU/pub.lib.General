"""Generated SmartDataObject implementation for AIigNameComposition_1."""
from __future__ import annotations
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
    from eu.algites.lib.naming.convention.aiig_name_fragments_segment_choice_1 import AIigNameFragmentsSegmentChoice_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.naming.convention.impl.intf.aiigd_name_composition_1 import AIigdNameComposition_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.naming.convention.aiig_name_composition_1 import AIigNameComposition_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigNameComposition_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameComposition', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdNameComposition_1(AIcTypedSmartDataObject, AIigdNameComposition_1):
    """Generated implementation; inherited fields use parent behavior."""

    def getSegmentsList(self) -> AIiBoundedList[AIigNameFragmentsSegmentChoice_1]:
        return self.get_OrCreateCollectionField('SegmentsList', False)

    def _getRaw_SegmentsList(self) -> AIiBoundedList[AIigNameFragmentsSegmentChoice_1]:
        return self.get_RawField('SegmentsList')

    def _isPresent_SegmentsList(self) -> bool:
        return self.isPresent_Field('SegmentsList')

    def _unset_SegmentsList(self) -> None:
        self.unset_Field('SegmentsList')

    def getNameCompositionId(self) -> str:
        return self.get_EffectiveField('NameCompositionId')

    def setNameCompositionId(self, a_value: object) -> None:
        self.set_RawField('NameCompositionId', a_value)

    def _getRaw_NameCompositionId(self) -> object:
        return self.get_RawField('NameCompositionId')

    def _isPresent_NameCompositionId(self) -> bool:
        return self.isPresent_Field('NameCompositionId')

    def _unset_NameCompositionId(self) -> None:
        self.unset_Field('NameCompositionId')

    def _setEmpty_NameCompositionId(self) -> None:
        self.set_EmptyField('NameCompositionId')

    def _isEmpty_NameCompositionId(self) -> bool:
        return self.isEmpty_Field('NameCompositionId')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdNameComposition_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigNameComposition_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getSegmentsList(self) -> AIiBoundedList[AIigNameFragmentsSegmentChoice_1]:
            """Return a non-mutating read-only view of SegmentsList."""
            return self._getReadOnlyCollectionField('SegmentsList', False)

        def getNameCompositionId(self) -> str:
            """Return a non-mutating read-only view of NameCompositionId."""
            return self._getReadOnlyEffectiveField('NameCompositionId')
