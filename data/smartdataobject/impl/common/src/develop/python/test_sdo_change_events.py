"""Transactional listeners over cyclic graphs and multiple unique SDO indexes."""
import gc
import weakref
import pytest
from eu.algites.lib.common.object.change.aic_change_listeners_manager import AIcChangeListenersManager
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from sdo_complex_change_graph_fixture import GraphNodeSDO, make_complex_graph, make_dual_indexed_list


class Recorder:
    def __init__(self, veto=None):
        self.before = []
        self.after = []
        self.veto = veto

    def beforeChange(self, event):
        self.before.append((event.getOrigin(), event.getPath().getSegments(), event.getNewValue()))
        if self.veto and self.veto(event):
            raise ValueError('veto')

    def afterChange(self, event):
        self.after.append((event.getOrigin(), event.getPath().getSegments(), event.getNewValue()))


def test_complex_cyclic_graph_emits_finite_matched_paths():
    nodes = make_complex_graph()
    root = nodes[0]
    recorder = Recorder()
    root.addChangeListener(recorder)
    nodes[5].setId('updated')
    assert root.getId() == 'node-0'
    assert nodes[5].getId() == 'updated'
    assert len(recorder.before) == len(recorder.after)
    assert len(recorder.before) >= 2
    assert len(recorder.before) < 4000
    assert [path for _, path, _ in recorder.before] == [path for _, path, _ in recorder.after]
    assert all(path[-1] == 'Id' for _, path, _ in recorder.before)
    assert all(origin is nodes[5] for origin, _, _ in recorder.before)


def test_before_veto_rolls_back_without_after_and_does_not_break_cycle():
    nodes = make_complex_graph()
    recorder = Recorder(lambda event: event.getNewValue() == 'forbidden')
    nodes[0].addChangeListener(recorder)
    with pytest.raises(ValueError, match='veto'):
        nodes[4].setId('forbidden')
    assert nodes[4].getId() == 'node-4'
    assert recorder.before
    assert not recorder.after
    nodes[4].setId('permitted')
    assert recorder.after


def test_nested_list_structure_and_child_changes_bubble_to_parent():
    root, child, *_ = make_complex_graph()
    ordinary = AIcBoundedList()
    root.setPayload(ordinary)
    recorder = Recorder()
    root.addChangeListener(recorder)
    ordinary.add(child)
    child.setId('new-child-id')
    assert ('Payload', 0, 'Id') in [p for _, p, _ in recorder.before]
    assert ('Payload',) in [p for _, p, _ in recorder.before]
    count = len(recorder.before)
    ordinary.removeAt(0)
    child.setId('no-longer-through-list')
    assert ('Payload', 0, 'Id') not in [p for _, p, _ in recorder.before[count:]]


def test_multiple_unique_indexes_validate_nested_key_before_write():
    nodes = make_complex_graph()
    indexed = make_dual_indexed_list(nodes)
    owner = GraphNodeSDO()
    owner.setPayload(indexed)
    by_id = indexed.map_by_key_id('ById')
    by_alias = indexed.map_by_key_id('ByAliasId')
    alias0 = nodes[0].getAlias()
    alias1 = nodes[1].getAlias()
    original_id = alias0.getId()
    alias0.setId('new-alias')
    assert by_alias['new-alias'] == (nodes[0],)
    assert original_id not in by_alias
    with pytest.raises(ValueError, match='Duplicate unique'):
        alias0.setId(alias1.getId())
    assert alias0.getId() == 'new-alias'
    assert by_alias['new-alias'] == (nodes[0],)
    with pytest.raises(ValueError, match='Duplicate unique'):
        nodes[0].setId(nodes[1].getId())
    assert by_id['node-0'] == (nodes[0],)
    nodes[0].setId('updated-id')
    assert by_id['updated-id'] == (nodes[0],)
    assert 'node-0' not in by_id


def test_weak_listener_is_collected_and_detach_is_identity_based():
    node = GraphNodeSDO()
    recorder = Recorder()
    node.addChangeListener(recorder)
    node.addChangeListener(recorder)
    node.setId('one')
    assert len(recorder.before) == 1
    node.removeChangeListener(recorder)
    node.setId('two')
    assert len(recorder.before) == 1
    node.addChangeListener(recorder)
    ref = weakref.ref(recorder)
    del recorder
    gc.collect()
    assert ref() is None
    node.setId('three')


def test_reused_complex_graph_still_has_consistent_equality_hash_and_clone():
    first = make_complex_graph()
    second = make_complex_graph()
    assert first[0] == second[0]
    assert hash(first[0]) == hash(second[0])
    cloned = first[0].deepClone()
    assert cloned == first[0]
    assert cloned is not first[0]
    cloned.getNext().setId('edited-clone')
    assert first[1].getId() == 'node-1'
    assert cloned != first[0]


def test_listener_cannot_mutate_another_sdo_during_before_change():
    first, second, *_ = make_complex_graph()

    class Reentrant:
        def beforeChange(self, event):
            second.setId('interleaved')
        def afterChange(self, event):
            pass

    listener = Reentrant()
    first.addChangeListener(listener)
    with pytest.raises(RuntimeError, match='Mutation during change listener'):
        first.setId('rejected')
    assert first.getId() == 'node-0'
    assert second.getId() == 'node-1'
    first.removeChangeListener(listener)
    first.setId('accepted')
    assert first.getId() == 'accepted'
