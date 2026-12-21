import pytest
from collections.abc import MutableMapping, MutableSequence
from eu.algites.lib.data.smartdataobject.impl.common.aii_smart_data_object_marshaller import AIiSmartDataObjectMarshaller
from eu.algites.lib.data.smartdataobject.impl.common.aic_sdo_read_only_multi_mapped_list import _SdoReadOnlyMap, _SdoReadOnlySequence


def test_marshaller_requires_nominal_contract():
    class Structural:
        def marshal(self, aObject: object, aRegistry: object) -> str:
            return str(aObject)

    class Nominal(AIiSmartDataObjectMarshaller):
        def marshal(self, aObject: object, aRegistry: object) -> str:
            return str(aObject)

    assert not isinstance(Structural(), AIiSmartDataObjectMarshaller)
    assert isinstance(Nominal(), AIiSmartDataObjectMarshaller)
    assert Nominal().marshal(42, None) == '42'
    with pytest.raises(TypeError):
        class Incomplete(AIiSmartDataObjectMarshaller):
            pass


def test_read_only_index_views_reject_even_empty_mutations():
    locMap = _SdoReadOnlyMap({})
    locSequence = _SdoReadOnlySequence([])
    assert isinstance(locMap, MutableMapping)
    assert isinstance(locSequence, MutableSequence)
    with pytest.raises(TypeError):
        locMap.clear()
    with pytest.raises(TypeError):
        locSequence.extend([])
