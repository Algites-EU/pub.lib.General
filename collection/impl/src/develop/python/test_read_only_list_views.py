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


def test_read_only_index_views_keep_java_like_mutable_interfaces():
    from collections.abc import MutableMapping, MutableSequence
    from eu.algites.lib.common.list.aic_key_definition import AIcKeyDefinition
    from eu.algites.lib.common.list.aii_key_definition import AIiKeyDefinition
    from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
    from eu.algites.lib.common.set.aic_read_only_multi_mapped_set import AIcReadOnlyMultiMappedSet
    definition = AIcKeyDefinition('key', lambda value: value, True)
    assert isinstance(definition, AIiKeyDefinition)
    for source, wrapper in ((AIcMultiMappedList([definition], ['a']), AIcReadOnlyMultiMappedList),
                            (AIcMultiMappedSet([definition], ['a']), AIcReadOnlyMultiMappedSet)):
        view = wrapper(source)
        mapping = view.get_one_key_map()
        assert isinstance(mapping, MutableMapping)
        assert mapping['a'] == ('a',)
        for mutate in (lambda: mapping.__setitem__('b', ('b',)),
                       lambda: mapping.__delitem__('a'), mapping.clear,
                       lambda: mapping.update({}), lambda: mapping.setdefault('a', ())):
            with pytest.raises(TypeError): mutate()
        assert list(source) == ['a']
        del source.get_one_key_map()['a']
        assert not mapping
    source = AIcMultiMappedList([definition], ['a'])
    sub = AIcReadOnlyMultiMappedList(source).sub_list(0, 1)
    assert isinstance(sub, MutableSequence)
    for mutate in (lambda: sub.__setitem__(0, 'b'), lambda: sub.__delitem__(0),
                   lambda: sub.insert(0, 'b'), sub.clear, lambda: sub.extend([])):
        with pytest.raises(TypeError): mutate()
    assert list(source) == ['a']
