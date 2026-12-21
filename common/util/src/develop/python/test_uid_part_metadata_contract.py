import pytest
from eu.algites.lib.common.enums.uiddata.aii_uid_part_metadata import AIiUidPartMetadata
from eu.algites.lib.common.enums.uiddata.air_uid_part_metadata import AIrUidPartMetadata
from eu.algites.lib.common.enums.uiddata.ain_uid_enum_data_origin import AInUidEnumDataOrigin


def test_nominal_uid_metadata():
    locMetadata = AIrUidPartMetadata(lambda: "Label", True)
    assert isinstance(locMetadata, AIiUidPartMetadata)
    assert locMetadata.displayLabelSupplier()() == "Label"
    assert locMetadata.requiredForOrigin() == {locOrigin: True for locOrigin in AInUidEnumDataOrigin}
    locMetadata.requiredForOrigin().clear()
    assert locMetadata.requiredForOrigin()


def test_missing_methods_rejected():
    with pytest.raises(TypeError):
        class Incomplete(AIiUidPartMetadata):
            pass


def test_incompatible_callable_rejected():
    from typing import Callable
    with pytest.raises(TypeError):
        class Invalid(AIrUidPartMetadata):
            def displayLabelSupplier(self) -> Callable[[str], str]:
                return lambda aValue: aValue
