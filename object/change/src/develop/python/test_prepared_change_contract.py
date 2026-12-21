import pytest
from eu.algites.lib.common.object.change.aii_prepared_change import AIiPreparedChange
from eu.algites.lib.common.object.change.aic_prepared_change import AIcPreparedChange


def test_nominal_contract_and_change_lifecycle():
    locEvents = []
    locChange = AIcPreparedChange(lambda: locEvents.append('before'),
                                 lambda: locEvents.append('commit'),
                                 lambda: locEvents.append('after'))
    assert isinstance(locChange, AIiPreparedChange)
    locChange.beforeChange()
    locChange.commitWithoutValidation()
    locChange.afterChange()
    assert locEvents == ['before', 'commit', 'after']


def test_incomplete_implementation_rejected():
    with pytest.raises(TypeError):
        class Incomplete(AIiPreparedChange):
            pass


def test_invalid_signature_rejected():
    with pytest.raises(TypeError):
        class Invalid(AIcPreparedChange):
            def beforeChange(self, aUnexpected: str) -> None:
                pass


def test_structural_match_is_not_nominal():
    class Unrelated:
        def beforeChange(self) -> None: pass
        def commitWithoutValidation(self) -> None: pass
        def afterChange(self) -> None: pass
    assert not isinstance(Unrelated(), AIiPreparedChange)
