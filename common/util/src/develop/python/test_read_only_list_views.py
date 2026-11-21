"""Mutation-proof read-only bounded/multi-mapped collection views."""
import pytest
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from eu.algites.lib.common.list.aic_read_only_bounded_list import AIcReadOnlyBoundedList
from eu.algites.lib.common.list.aic_read_only_multi_mapped_list import AIcReadOnlyMultiMappedList


def test_bounded_view_is_live_and_unmodifiable():
    source = AIcBoundedList(); source.append('a')
    view = AIcReadOnlyBoundedList(source)
    assert not source.isReadOnly()
    assert view.isReadOnly() and view[0] == 'a'
    for mutate in (lambda: view.append('x'), lambda: view.clear(),
                   lambda: view.pop(), lambda: view.modifyAtomically(lambda values: None)):
        with pytest.raises(TypeError): mutate()
    source.append('b')
    assert list(view) == ['a', 'b']


def test_multi_mapped_view_rejects_index_mutations():
    source = AIcMultiMappedList()
    view = AIcReadOnlyMultiMappedList(source)
    assert view.isReadOnly() and len(view) == 0
    with pytest.raises(TypeError): view.add_key_definition(None)
    with pytest.raises(TypeError): view.clear_key_definitions()


def test_live_supplier_view_follows_later_list_replacement():
    """Previously retrieved read-only views observe later writes and replacements."""
    slot = [AIcBoundedList()]
    view = AIcReadOnlyBoundedList(lambda: slot[0])
    assert list(view) == []
    slot[0] = AIcBoundedList()
    slot[0].append('later')
    assert list(view) == ['later']
    with pytest.raises(TypeError):
        view.append('forbidden')


def test_live_supplier_index_map_follows_later_index_replacement():
    """Even an already acquired key map resolves the latest indexed list."""
    from eu.algites.lib.common.list.aic_key_definition import AIcKeyDefinition
    definition = AIcKeyDefinition('key', lambda value: value, unique=True)
    slot = [AIcMultiMappedList([definition])]
    view = AIcReadOnlyMultiMappedList(lambda: slot[0])
    original_map = view.map_by_key_type(definition)
    replacement = AIcMultiMappedList([definition])
    replacement.append('later')
    slot[0] = replacement
    assert original_map['later'] == ('later',)
    with pytest.raises(TypeError):
        original_map['later'] = ('modified',)
