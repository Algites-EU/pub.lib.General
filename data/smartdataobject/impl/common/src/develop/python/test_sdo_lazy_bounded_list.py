from __future__ import annotations
import pytest
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding

class Names(AIiDataObject):
    """Minimal declared collection contract for lazy-binding regressions."""
    @AIaDataObjectField(dataFieldName='names')
    def getNamesList(self) -> AIiBoundedList[str]:
        """Return the bounded list of names."""
        ...

@AIaSmartDataObjectImplementationBinding(readContracts=(Names,))
class NamesSDO(AIcTypedSmartDataObject, Names):
    """Concrete fixture exposing a generated-style collection getter."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getNamesList(self) -> AIiBoundedList[str]:
        """Resolve an existing list or an unattached field-bound view."""
        return self.get_OrCreateCollectionField('NamesList', False)


def test_writable_lazy_field_attaches_on_first_real_write() -> None:
    """Reading an absent list, clearing or adding empty items does not attach it."""
    item = NamesSDO()
    first = item.getNamesList()
    assert not item.isRawFieldPresent('NamesList')
    assert list(first) == []
    first.clear()
    first.extend(())
    assert not item.isRawFieldPresent('NamesList')
    first.append('a')
    assert item.isRawFieldPresent('NamesList')
    assert list(item.getNamesList()) == ['a']
    assert list(first) == ['a']


def test_writable_lazy_field_failed_mutation_is_not_attached() -> None:
    """A raising candidate callback leaves the original field completely unset."""
    item = NamesSDO()
    pending = item.getNamesList()
    def fail(values):
        """Change a detached candidate and then fail before commit."""
        values.append('temporary')
        raise ValueError('callback failure')
    with pytest.raises(ValueError, match='callback failure'):
        pending.modifyAtomically(fail)
    assert not item.isRawFieldPresent('NamesList')
    assert list(pending) == []


def test_writable_lazy_field_tracks_replacement_and_unset() -> None:
    """An old lazy view follows subsequent raw replacement or unsetting."""
    item = NamesSDO()
    pending = item.getNamesList()
    other = item._newCollectionField('NamesList', False)
    other.append('replacement')
    item.set_RawField('NamesList', other)
    assert list(pending) == ['replacement']
    item.unset_Field('NamesList')
    assert list(pending) == []
    pending.append('new')
    assert list(item.getNamesList()) == ['new']
