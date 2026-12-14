"""Regression tests for lazy indexed SDO fields and live key-map views."""
from __future__ import annotations

import pytest

from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
from eu.algites.lib.common.list.aic_key_definition import AIcKeyDefinition
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import (
    AIaSmartDataObjectImplementationBinding,
)


class IndexedNames(AIiDataObject):
    """Small metadata-bearing contract for one indexed list field."""

    @AIaDataObjectField(dataFieldName='names')
    def getNamesList(self) -> AIiMultiMappedList[str]:
        """Return the indexed names list."""
        ...


@AIaSmartDataObjectImplementationBinding(readContracts=(IndexedNames,))
class IndexedNamesSDO(AIcTypedSmartDataObject, IndexedNames):
    """Generated-style test fixture with indexed list access."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)


    def getNamesList(self) -> AIiMultiMappedList[str]:
        """Return an indexed list without materializing an absent field."""
        return self.get_OrCreateCollectionField('NamesList', True)


def test_indexed_absent_field_lazy_writes_and_live_views() -> None:
    """Reads, no-op writes and failing edits keep field absent until first insertion."""
    obj = IndexedNamesSDO()
    view = obj.getNamesList()
    assert isinstance(view, AIiMultiMappedList)
    assert not obj.isRawFieldPresent('NamesList')
    assert view.get_key_count() == 0
    view.clear()
    view.extend(())
    assert not obj.isRawFieldPresent('NamesList')
    with pytest.raises(ValueError):
        view.modifyAtomically(lambda values: (values.append('bad'), (_ for _ in ()).throw(ValueError('fail'))))
    assert not obj.isRawFieldPresent('NamesList')
    view.append('alpha')
    assert obj.isRawFieldPresent('NamesList')
    assert list(view) == ['alpha']
    replacement = obj._newCollectionField('NamesList', True)
    replacement.append('replacement')
    obj.set_RawField('NamesList', replacement)
    assert list(view) == ['replacement']
    obj.unset_Field('NamesList')
    assert list(view) == []


def test_indexed_key_maps_follow_replacement_and_prevent_invalid_insert() -> None:
    """Cached map retains identity and follows the new list when fields are replaced."""
    obj = IndexedNamesSDO()
    view = obj.getNamesList()
    key = AIcKeyDefinition('by-name', lambda value: value, unique=True)
    view.add_key_definition(key)
    assert obj.isRawFieldPresent('NamesList')
    index = view.map_by_key_type(key)
    assert index is view.map_by_key_type(key)
    view.append('first')
    assert index['first'] == ('first',)
    with pytest.raises(ValueError):
        view.append('first')
    assert list(view) == ['first']
    replacement = obj._newCollectionField('NamesList', True)
    replacement.add_key_definition(key)
    replacement.append('second')
    obj.set_RawField('NamesList', replacement)
    assert index['second'] == ('second',)
    del index['second']
    assert list(view) == []


def test_deferred_empty_sublist_attaches_only_after_insert() -> None:
    """An empty indexed membership sublist may insert its first item lazily."""
    obj = IndexedNamesSDO()
    sublist = obj.getNamesList().sub_list(0, 0)
    assert list(sublist) == []
    assert not obj.isRawFieldPresent('NamesList')
    sublist.insert(0, 'inserted')
    assert obj.isRawFieldPresent('NamesList')
    assert list(sublist) == ['inserted']
    assert list(obj.getNamesList()) == ['inserted']
