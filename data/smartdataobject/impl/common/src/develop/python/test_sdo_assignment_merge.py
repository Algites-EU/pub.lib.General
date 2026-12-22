"""Python parity checks for assignment, proxy sources and indexed graph merge."""
import pytest
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_key_conflict_exception import AIxSdoMergeKeyConflictException
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_key_selection_exception import AIxSdoMergeKeySelectionException
from eu.algites.lib.common.object.merging.aing_list_merge_strategy_1 import AIngListMergeStrategy_1
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import AIiSdoMergePolicy
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.smartdataobject.impl.common.aic_sdo_resolved_key_definition import AIcSdoResolvedKeyDefinition
from sdo_complex_change_graph_fixture import GraphNodeSDO, make_complex_graph, make_dual_indexed_list


def node(value):
    result = GraphNodeSDO()
    result.setId(value)
    return result


def test_assign_proxy_preserves_missing_fields():
    target = node('target')
    old = node('old')
    target.setNext(old)
    source = node('source')
    target.assignReferencesFrom(AIcSmartDataObjectProxy(source))
    assert target.getId() == 'source'
    assert target.getNext() is old


def test_deep_assign_proxy_isolates_nested_graph():
    originals = make_complex_graph()
    target = node('target')
    target.assignFromDeepCloneOf(AIcSmartDataObjectProxy(originals[0]))
    assert target.getNext() is not originals[1]
    originals[1].setId('changed')
    assert target.getNext().getId() == 'node-1'


def test_recursive_merge_cyclic_graph_retains_nested_target():
    target = make_complex_graph()
    source = make_complex_graph()
    source[4].setId('new-four')
    original_child = target[0].getNext()
    target[0].mergeReferencesFrom(AIcSmartDataObjectProxy(source[0]))
    assert target[0].getNext() is original_child
    assert target[4].getId() == 'new-four'


def test_bounded_append_distinct():
    target, source = node('target'), node('source')
    target_list = AIcBoundedList()
    source_list = AIcBoundedList()
    target_list.extend(['one', 'two'])
    source_list.extend(['two', 'three'])
    target.setPayload(target_list)
    source.setPayload(source_list)
    target.mergeReferencesFrom(source)
    assert target.getPayload() is target_list
    assert list(target_list) == ['one', 'two', 'three']


def test_multi_index_conflict_preserves_candidate_and_live_views():
    original = make_complex_graph()
    target_list = make_dual_indexed_list(original)
    target, source = node('holder'), node('holder')
    target.setPayload(target_list)
    view_id = target_list.map_by_key_id('ById')
    view_alias = target_list.map_by_key_id('ByAliasId')
    clone = original[0].deepClone()
    clone.getAlias().setId(original[1].getAlias().getId())
    definitions = (AIcSdoResolvedKeyDefinition('ById', ('Id',), True),
                   AIcSdoResolvedKeyDefinition('ByAliasId', ('Alias.Id',), True))
    incoming = AIcMultiMappedList(definitions, dynamic_key_defs=False)
    incoming.append(clone)
    source.setPayload(incoming)

    class ById(AIiSdoMergePolicy):
        def mergeKeyId(self, aPath: str) -> str | None: return 'ById'

    with pytest.raises(AIxSdoMergeKeyConflictException, match='Duplicate unique'):
        target.mergeReferencesFrom(AIcSmartDataObjectProxy(source), ById())
    assert target_list[0] is original[0]
    assert view_id['node-0'] == (original[0],)
    assert view_alias[original[0].getAlias().getId()] == (original[0],)


def test_ambiguous_merge_key_requires_policy():
    original = make_complex_graph()
    target = node('holder')
    target_list = make_dual_indexed_list(original)
    target.setPayload(target_list)
    source = node('holder')
    incoming = AIcMultiMappedList((AIcSdoResolvedKeyDefinition('ById', ('Id',), True),
                                   AIcSdoResolvedKeyDefinition('ByAliasId', ('Alias.Id',), True)),
                                  dynamic_key_defs=False)
    incoming.append(original[2].deepClone())
    source.setPayload(incoming)
    with pytest.raises(AIxSdoMergeKeySelectionException, match='Ambiguous'):
        target.mergeReferencesFrom(source)
    assert len(target_list) == 2


def test_merge_failure_in_last_field_does_not_commit_earlier_field():
    original = make_complex_graph()
    target, source = node('original-id'), node('new-id')
    original_list = make_dual_indexed_list(original)
    target.setPayload(original_list)
    view = original_list.map_by_key_id('ById')
    clone = original[0].deepClone()
    clone.getAlias().setId(original[1].getAlias().getId())
    source_list = AIcMultiMappedList((AIcSdoResolvedKeyDefinition('ById', ('Id',), True),
                                     AIcSdoResolvedKeyDefinition('ByAliasId', ('Alias.Id',), True)),
                                    dynamic_key_defs=False)
    source_list.append(clone)
    source.setPayload(source_list)

    class ById(AIiSdoMergePolicy):
        def mergeKeyId(self, aPath: str) -> str | None: return 'ById'

    with pytest.raises(AIxSdoMergeKeyConflictException, match='Duplicate unique'):
        target.mergeReferencesFrom(source, ById())
    assert target.getId() == 'original-id'
    assert target.getPayload() is original_list
    assert view['node-0'] == (original[0],)


def test_before_all_then_commit_all_then_after_all_and_veto():
    from eu.algites.lib.common.object.change.aix_change_rejected_exception import AIxChangeRejectedException
    target, source = node('OLD'), node('NEW')
    source.setPayload(AIcBoundedList())
    events = []

    class Observer:
        def beforeChange(self, event):
            events.append(('before', event.getFieldName(), target.getId()))
            if event.getFieldName() == 'Payload':
                raise ValueError('payload veto')
        def afterChange(self, event):
            events.append(('after', event.getFieldName(), target.getId()))

    observer = Observer()
    target.addChangeListener(observer)
    with pytest.raises(AIxChangeRejectedException, match='payload veto'):
        target.assignReferencesFrom(source)
    assert target.getId() == 'OLD'
    assert not target.isRawFieldPresent('Payload')
    assert events == [('before', 'Id', 'OLD'), ('before', 'Payload', 'OLD')]
    target.removeChangeListener(observer)
    events.clear()

    class Recorder:
        def beforeChange(self, event):
            events.append(('before', event.getFieldName(), target.getId()))
        def afterChange(self, event):
            events.append(('after', event.getFieldName(), target.getId()))

    recorder = Recorder()
    target.addChangeListener(recorder)
    target.assignReferencesFrom(source)
    assert events == [('before', 'Id', 'OLD'), ('before', 'Payload', 'OLD'),
                      ('after', 'Id', 'NEW'), ('after', 'Payload', 'NEW')]


def test_after_failure_does_not_prevent_other_observers_or_other_fields():
    from eu.algites.lib.common.object.change.aix_change_notification_exception import AIxChangeNotificationException
    target, source = node('OLD'), node('NEW')
    source.setPayload(AIcBoundedList())
    calls = []

    class Failing:
        def beforeChange(self, event): pass
        def afterChange(self, event):
            calls.append(('failing', event.getFieldName()))
            raise ValueError('observer failure')

    class Receiving:
        def beforeChange(self, event): pass
        def afterChange(self, event):
            calls.append(('receiving', event.getFieldName()))

    failing, receiving = Failing(), Receiving()
    target.addChangeListener(failing)
    target.addChangeListener(receiving)
    with pytest.raises(AIxChangeNotificationException) as exception:
        target.assignReferencesFrom(source)
    assert target.getId() == 'NEW'
    assert target.getPayload() is source.getPayload()
    assert calls == [('failing', 'Id'), ('receiving', 'Id'),
                     ('failing', 'Payload'), ('receiving', 'Payload')]
    assert exception.value.failures


def test_cyclic_graph_merge_notifies_before_original_and_after_final_state():
    targets, sources = make_complex_graph(), make_complex_graph()
    sources[5].setId('UPDATED-FIVE')
    before_ids, after_ids = [], []

    class GraphListener:
        def beforeChange(self, event):
            if event.getOrigin() is targets[5] and event.getFieldName() == 'Id':
                before_ids.append(targets[5].getId())
        def afterChange(self, event):
            if event.getOrigin() is targets[5] and event.getFieldName() == 'Id':
                after_ids.append(targets[5].getId())

    listener = GraphListener()
    targets[0].addChangeListener(listener)
    targets[0].mergeReferencesFrom(sources[0])
    assert before_ids and len(before_ids) == len(after_ids)
    assert set(before_ids) == {'node-5'}
    assert set(after_ids) == {'UPDATED-FIVE'}


def test_two_indexed_items_can_swap_unique_keys_in_one_merge():
    a, b = node('A'), node('B')
    indexed = AIcMultiMappedList(
        (AIcSdoResolvedKeyDefinition('ById', ('Id',), True),),
        dynamic_key_defs=False)
    indexed.extend([a, b])
    target = node('holder')
    target.setPayload(indexed)
    target.setNext(a)
    target.setAlias(b)
    source = node('holder')
    source.setNext(node('B'))
    source.setAlias(node('A'))
    by_id = indexed.map_by_key_id('ById')
    target.mergeReferencesFrom(source)
    assert target.getNext() is a and target.getAlias() is b
    assert a.getId() == 'B' and b.getId() == 'A'
    assert by_id['A'] == (b,)
    assert by_id['B'] == (a,)


def test_keyed_merge_remove_missing():
    from eu.algites.lib.common.object.merging.aing_list_merge_strategy_1 import AIngListMergeStrategy_1
    original = make_complex_graph()
    target_list = make_dual_indexed_list(original)
    target, source = node('holder'), node('holder')
    target.setPayload(target_list)
    incoming = AIcMultiMappedList((AIcSdoResolvedKeyDefinition('ById', ('Id',), True),
                                  AIcSdoResolvedKeyDefinition('ByAliasId', ('Alias.Id',), True)),
                                 dynamic_key_defs=False)
    incoming.append(original[0].deepClone())
    source.setPayload(incoming)

    class RemoveMissing(AIiSdoMergePolicy):
        def mergeKeyId(self, aPath: str) -> str | None: return 'ById'
        def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1:
            return AIngListMergeStrategy_1.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING

    target.mergeReferencesFrom(source, RemoveMissing())
    assert target.getPayload() is target_list
    assert [item.getId() for item in target_list] == ['node-0']
    assert 'node-1' not in target_list.map_by_key_id('ById')

def test_all_equality_and_position_merge_strategies():
    from eu.algites.lib.common.object.merging.aing_list_merge_strategy_1 import AIngListMergeStrategy_1 as S
    cases = {
        S.REPLACE_REFERENCE: ['B','D','D'],
        S.ASSIGN_ITEMS: ['B','D','D'],
        S.APPEND_ALL_ITEMS: ['A','B','C','B','D','D'],
        S.APPEND_DISTINCT_ITEMS: ['A','B','C','D'],
        S.PREPEND_ALL_ITEMS: ['B','D','D','A','B','C'],
        S.PREPEND_DISTINCT_ITEMS: ['D','A','B','C'],
        S.PRESERVE_EXISTING_ITEMS: ['A','B','C'],
        S.REMOVE_MATCHING_ITEMS: ['A','C'],
        S.RETAIN_MATCHING_ITEMS: ['B'],
        S.MERGE_MATCHING_ITEMS_ONLY: ['A','B','C'],
        S.MERGE_BY_INDEX: ['B','D','D'],
    }
    for strategy, expected in cases.items():
        class Policy(AIiSdoMergePolicy):
            def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1: return strategy
        target, source = node('target'), node('source')
        current, incoming = AIcBoundedList(), AIcBoundedList()
        current.extend(['A','B','C'])
        incoming.extend(['B','D','D'])
        target.setPayload(current)
        source.setPayload(incoming)
        target.mergeReferencesFrom(source, Policy())
        assert list(target.getPayload()) == expected, strategy
        assert target.getPayload() is (incoming if strategy is S.REPLACE_REFERENCE else current), strategy
        assert list(incoming) == ['B','D','D']

def test_keyed_selection_merge_strategies():
    from eu.algites.lib.common.object.merging.aing_list_merge_strategy_1 import AIngListMergeStrategy_1 as S
    cases = {
        S.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING: ['a','b','c'],
        S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING: ['b','c'],
        S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND: ['a','b'],
        S.REMOVE_MATCHING_ITEMS_BY_KEY: ['a'],
        S.RETAIN_MATCHING_ITEMS_BY_KEY: ['b'],
    }
    for strategy, expected in cases.items():
        class Policy(AIiSdoMergePolicy):
            def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1: return strategy
        definition = (AIcSdoResolvedKeyDefinition('ById', ('Id',), True),)
        current = AIcMultiMappedList(definition, dynamic_key_defs=False)
        incoming = AIcMultiMappedList(definition, dynamic_key_defs=False)
        current.extend([node('a'), node('b')])
        incoming.extend([node('b'), node('c')])
        target, source = node('target'), node('source')
        target.setPayload(current)
        source.setPayload(incoming)
        target.mergeReferencesFrom(source, Policy())
        assert target.getPayload() is current
        assert [item.getId() for item in current] == expected, strategy
        assert [item.getId() for item in incoming] == ['b','c']


def test_set_merge_and_prospective_member_collision():
    from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
    from eu.algites.lib.common.object.change.aix_change_rejected_exception import AIxChangeRejectedException
    owner, source = node('owner'), node('source')
    target_set, source_set = AIcBoundedSet(), AIcBoundedSet()
    target_set.addAll(['one', 'two'])
    source_set.addAll(['two', 'three'])
    owner.setPayload(target_set)
    source.setPayload(source_set)
    owner.mergeReferencesFrom(source)
    assert owner.getPayload() is target_set
    assert list(target_set) == ['one', 'two', 'three']
    first, second = node('first'), node('second')
    members = AIcBoundedSet()
    members.addAll([first, second])
    owner.setPayload(members)
    with pytest.raises(AIxChangeRejectedException):
        second.setId('first')
    assert second.getId() == 'second'


def test_graph_merge_collection_cycle_and_shared_target_identity():
    from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import AIngListMergeStrategy_1 as S
    class ByIndex(AIiSdoMergePolicy):
        def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1: return S.MERGE_BY_INDEX
    target, child, source, incoming = (node(v) for v in ('target', 'old', 'source', 'new'))
    current, supplied = AIcBoundedList(), AIcBoundedList()
    current.extend([child, child])
    supplied.extend([incoming, incoming])
    target.setPayload(current)
    source.setPayload(supplied)
    child.setNext(target)
    incoming.setNext(source)
    target.setAlias(child)
    source.setAlias(incoming)
    target.mergeReferencesFrom(source, ByIndex())
    assert target.getPayload() is current
    assert current[0] is current[1] is child is target.getAlias()
    assert child.getNext() is target and child.getId() == 'new'
    assert incoming.getNext() is source


def test_graph_merge_collection_veto_does_not_mutate_any_node():
    from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import AIngListMergeStrategy_1 as S
    from eu.algites.lib.common.object.change.aix_change_rejected_exception import AIxChangeRejectedException
    class ByIndex(AIiSdoMergePolicy):
        def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1: return S.MERGE_BY_INDEX
    target, child, source, incoming = (node(v) for v in ('target', 'old', 'source', 'new'))
    current, supplied = AIcBoundedList(), AIcBoundedList()
    current.append(child)
    supplied.extend([incoming, node('append')])
    target.setPayload(current)
    source.setPayload(supplied)
    class Veto:
        def beforeChange(self, event): raise ValueError('veto child')
        def afterChange(self, event): raise AssertionError('no commit expected')
    listener = Veto()
    child.addChangeListener(listener)
    with pytest.raises(AIxChangeRejectedException, match='veto child'):
        target.mergeReferencesFrom(source, ByIndex())
    assert target.getId() == 'target' and child.getId() == 'old'
    assert target.getPayload() is current and list(current) == [child]


def test_graph_merge_mapped_items_swap_keys_and_keep_identity():
    from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import AIngListMergeStrategy_1 as S
    class ByIndex(AIiSdoMergePolicy):
        def listStrategy(self, aPath: str, aMapped: bool) -> AIngListMergeStrategy_1: return S.MERGE_BY_INDEX
    definition = (AIcSdoResolvedKeyDefinition('ById', ('Id',), True),)
    current = AIcMultiMappedList(definition, dynamic_key_defs=False)
    supplied = AIcMultiMappedList(definition, dynamic_key_defs=False)
    a, b = node('A'), node('B')
    current.extend([a, b])
    supplied.extend([node('B'), node('A'), node('C')])
    target, source = node('target'), node('source')
    target.setPayload(current)
    source.setPayload(supplied)
    view = current.map_by_key_id('ById')
    target.mergeReferencesFrom(source, ByIndex())
    assert current[0] is a and current[1] is b
    assert view['B'][0] is a and view['A'][0] is b
    assert view['C'][0] is supplied[2]


def test_graph_merge_rejects_divergent_source_for_shared_target():
    from eu.algites.lib.data.smartdataobject.aix_sdo_merge_shared_target_conflict_exception import AIxSdoMergeSharedTargetConflictException
    target, source, shared = node('target'), node('source'), node('old')
    target.setNext(shared)
    target.setAlias(shared)
    source.setNext(node('one'))
    source.setAlias(node('two'))
    with pytest.raises(AIxSdoMergeSharedTargetConflictException, match='Shared target'):
        target.mergeReferencesFrom(source)
    assert target.getId() == 'target' and shared.getId() == 'old'


def test_after_change_observer_sees_final_index_before_any_item_notification():
    locA, locB = node('A'), node('B')
    locIndex = AIcMultiMappedList((AIcSdoResolvedKeyDefinition('ById', ('Id',), True),), dynamic_key_defs=False)
    locIndex.extend([locA, locB])
    locTarget, locSource = node('old'), node('new')
    locTarget.setPayload(locIndex)
    locTarget.setNext(locA)
    locTarget.setAlias(locB)
    locSource.setNext(node('B'))
    locSource.setAlias(node('A'))
    locView = locIndex.map_by_key_id('ById')
    locObserved = []
    class Observer:
        def beforeChange(self, aEvent): pass
        def afterChange(self, aEvent):
            if aEvent.getOrigin() is locTarget and aEvent.getFieldName() == 'Id':
                locObserved.append((locView['A'][0], locView['B'][0]))
    locObserver = Observer()
    locTarget.addChangeListener(locObserver)
    locTarget.mergeReferencesFrom(locSource)
    assert len(locObserved) == 1
    assert locObserved[0][0] is locB and locObserved[0][1] is locA
