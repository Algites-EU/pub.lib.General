"""Generated SmartDataObject implementation for AIigNameFragmentsSegmentValue_1."""
from __future__ import annotations
from eu.algites.lib.naming.convention.aing_name_fragments_segment_value_kind_1 import AIngNameFragmentsSegmentValueKind_1
from typing import TYPE_CHECKING

if TYPE_CHECKING:
    from eu.algites.lib.naming.convention.aiig_name_fragments_segment_value_content_1 import AIigNameFragmentsSegmentValueContent_1
from eu.algites.lib.data.dataobject.aicd_data_object import AIcdDataObject
from eu.algites.lib.data.dataobject.ain_field_setter_inheritance_policy import AInFieldSetterInheritancePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.dataobject.yamldefs.aia_data_object_yaml_schema import AIaDataObjectYamlSchema
from eu.algites.lib.data.dataobject.jsondefs.aia_data_object_json_schema import AIaDataObjectJsonSchema
from eu.algites.lib.naming.convention.impl.intf.aiigd_name_fragments_segment_value_1 import AIigdNameFragmentsSegmentValue_1
from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding
from eu.algites.lib.naming.convention.aiig_name_fragments_segment_value_1 import AIigNameFragmentsSegmentValue_1


@AIaSmartDataObjectImplementationBinding(readContracts=(AIigNameFragmentsSegmentValue_1,))
@AIcdDataObject(setter_inheritance_policy=AInFieldSetterInheritancePolicy.INHERIT_AS_GENERIC_PARAMETER)
@AIaDataObjectJsonSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValue', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
@AIaDataObjectYamlSchema(schema_id='eu.algites.lib.naming.convention.common-naming-conventions#/$defs/NameFragmentsSegmentValue', schema_version=1, schema_url='', data_source_schema_url_field='', data_source_schema_identifier_field='', data_source_schema_version_field='')
class AIcgdNameFragmentsSegmentValue_1(AIcTypedSmartDataObject, AIigdNameFragmentsSegmentValue_1):
    """Generated implementation; inherited fields use parent behavior."""

    def getKind(self) -> AIngNameFragmentsSegmentValueKind_1:
        return self.get_EffectiveField('Kind')

    def setKind(self, a_value: object) -> None:
        self.set_RawField('Kind', a_value)

    def _getRaw_Kind(self) -> object:
        return self.get_RawField('Kind')

    def _isPresent_Kind(self) -> bool:
        return self.isPresent_Field('Kind')

    def _unset_Kind(self) -> None:
        self.unset_Field('Kind')

    def getContent(self) -> AIigNameFragmentsSegmentValueContent_1:
        return self.get_EffectiveField('Content')

    def setContent(self, a_value: AIigNameFragmentsSegmentValueContent_1) -> None:
        self.set_RawField('Content', a_value)

    def _getRaw_Content(self) -> AIigNameFragmentsSegmentValueContent_1:
        return self.get_RawField('Content')

    def _isPresent_Content(self) -> bool:
        return self.isPresent_Field('Content')

    def _unset_Content(self) -> None:
        self.unset_Field('Content')

    def __init__(self, aMapping=None):
        """Initialize writable semantic fields and one stable read-only proxy."""
        super().__init__(aMapping)
        self._sdo_read_only_proxy = self.ROP(self)

    def getReadOnlyProxy(self) -> "AIcgdNameFragmentsSegmentValue_1.ROP":
        """Return this SDO instance’s unique live read-only proxy."""
        return self._sdo_read_only_proxy

    class ROP(AIcSmartDataObjectProxy, AIigNameFragmentsSegmentValue_1):
        """Read-only schema interface projection with stable nested SDO identity."""
        def __init__(self, aOwner):
            """Retain the parent SDO; never examine an incomplete object."""
            super().__init__(aOwner)

        def getKind(self) -> AIngNameFragmentsSegmentValueKind_1:
            """Return a non-mutating read-only view of Kind."""
            return self._getReadOnlyEffectiveField('Kind')

        def getContent(self) -> AIigNameFragmentsSegmentValueContent_1:
            """Return a non-mutating read-only view of Content."""
            return self._getReadOnlyEffectiveField('Content')
