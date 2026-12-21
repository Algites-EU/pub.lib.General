"""Graph-aware policy matrix: membership, identity and immutable alternatives."""
from dataclasses import dataclass
import pytest
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet
from eu.algites.lib.data.smartdataobject.aii_sdo_merge_policy import (
    AIiSdoMergePolicy, AIngListMergeStrategy_1 as S, AIngValueMergeStrategy_1 as V)
from eu.algites.lib.data.smartdataobject.aix_sdo_merge_conflict_exception import AIxSdoMergeConflictException
from eu.algites.lib.data.smartdataobject.impl.common.aic_sdo_resolved_key_definition import AIcSdoResolvedKeyDefinition
from eu.algites.lib.data.smartdataobject.impl.common.aic_variant_smart_data_object import AIcVariantSmartDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aii_variant_value import AIiVariantValue
from sdo_complex_change_graph_fixture import GraphNode, GraphNodeSDO


def node(aId):
    locNode = GraphNodeSDO()
    locNode.setId(aId)
    return locNode


class Policy(AIiSdoMergePolicy):
    def __init__(self, aMode, aValue=V.MERGE_VALUE, aMatched=V.MERGE_VALUE):
        self.mode, self.value, self.matched = aMode, aValue, aMatched
    def listStrategy(self, aPath: str, aMapped: bool) -> S: return self.mode
    def valueStrategy(self, aPath: str) -> V: return self.value
    def matchedItemValueStrategy(self, aPath: str) -> V: return self.matched


def collection(aMapped, aSet, aValues):
    locDef = (AIcSdoResolvedKeyDefinition('ById', ('Id',), True),)
    if aMapped:
        locResult = (AIcMultiMappedSet if aSet else AIcMultiMappedList)(locDef, dynamic_key_defs=False)
    else:
        locResult = AIcBoundedSet() if aSet else AIcBoundedList()
    if aSet: locResult.addAll(aValues)
    else: locResult.extend(aValues)
    return locResult


def test_all_policies_on_all_managed_collection_kinds():
    locExpected = {
        S.REPLACE_REFERENCE: 'BD', S.ASSIGN_ITEMS: 'BD',
        S.APPEND_ALL_ITEMS: 'ABCBD', S.APPEND_DISTINCT_ITEMS: 'ABCD',
        S.PREPEND_ALL_ITEMS: 'BDABC', S.PREPEND_DISTINCT_ITEMS: 'DABC',
        S.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING: 'ABCD',
        S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING: 'BD',
        S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND: 'ABC',
        S.MERGE_MATCHING_ITEMS_ONLY: 'ABC', S.PRESERVE_EXISTING_ITEMS: 'ABC',
        S.REMOVE_MATCHING_ITEMS: 'AC', S.REMOVE_MATCHING_ITEMS_BY_KEY: 'AC',
        S.RETAIN_MATCHING_ITEMS: 'B', S.RETAIN_MATCHING_ITEMS_BY_KEY: 'B',
        S.MERGE_BY_INDEX: 'BDC',
    }
    locKeyModes = {S.MERGE_ITEMS_MATCHING_KEY_PRESERVE_MISSING,
                   S.MERGE_ITEMS_MATCHING_KEY_REMOVE_MISSING,
                   S.MERGE_ITEMS_MATCHING_KEY_ONLY_WITHOUT_APPEND,
                   S.REMOVE_MATCHING_ITEMS_BY_KEY, S.RETAIN_MATCHING_ITEMS_BY_KEY}
    assert set(locExpected) == set(S)
    for locMapped in (False, True):
        for locSet in (False, True):
            for locMode, locIds in locExpected.items():
                locTarget, locSource = node('target'), node('source')
                locOld = [node(k) for k in 'ABC']
                locNew = [node(k) for k in 'BD']
                locCurrent = collection(locMapped, locSet, locOld)
                locIncoming = collection(locMapped, locSet, locNew)
                locTarget.setPayload(locCurrent)
                locSource.setPayload(locIncoming)
                if (not locMapped and locMode in locKeyModes or
                        locMapped and not locSet and locMode in (S.APPEND_ALL_ITEMS, S.PREPEND_ALL_ITEMS)):
                    with pytest.raises(AIxSdoMergeConflictException):
                        locTarget.mergeReferencesFrom(locSource, Policy(locMode))
                    assert locTarget.getId() == 'target'
                    assert [x.getId() for x in locCurrent] == list('ABC')
                    continue
                locTarget.mergeReferencesFrom(locSource, Policy(locMode))
                if locSet and locMode is S.APPEND_ALL_ITEMS: locIds = 'ABCD'
                if locSet and locMode is S.PREPEND_ALL_ITEMS: locIds = 'BDAC'
                locResult = locTarget.getPayload()
                assert [x.getId() for x in locResult] == list(locIds), (locMapped, locSet, locMode)
                assert locResult is (locIncoming if locMode is S.REPLACE_REFERENCE else locCurrent)
                assert [x.getId() for x in locIncoming] == list('BD')
                if locMode is S.MERGE_BY_INDEX:
                    assert list(locResult)[0] is locOld[0]
                    assert list(locResult)[1] is locOld[1]
                if locMode in locKeyModes and locMode not in (S.REMOVE_MATCHING_ITEMS_BY_KEY, S.RETAIN_MATCHING_ITEMS_BY_KEY):
                    assert next(x for x in locResult if x.getId() == 'B') is locOld[1]


def test_value_replacement_overrides_collection_policy_and_matched_replacement():
    for locMapped in (False, True):
        for locSet in (False, True):
            locTarget, locSource, locOld, locNew = (node(x) for x in ('target', 'source', 'old', 'new'))
            locCurrent = collection(locMapped, locSet, [locOld])
            locIncoming = collection(locMapped, locSet, [locNew])
            locTarget.setPayload(locCurrent)
            locSource.setPayload(locIncoming)
            locTarget.mergeReferencesFrom(locSource, Policy(S.PRESERVE_EXISTING_ITEMS, V.REPLACE_VALUE))
            assert locTarget.getPayload() is locIncoming
            locTarget.setPayload(locCurrent)
            locTarget.mergeReferencesFrom(locSource, Policy(S.MERGE_BY_INDEX, aMatched=V.REPLACE_VALUE))
            assert locTarget.getPayload() is locCurrent
            assert next(iter(locCurrent)) is locNew and locOld.getId() == 'old'


class Branch(AIiDataObject):
    __data_object_choice_variant_imports__ = (f'{__name__}:NodeBranch', f'{__name__}:ScalarBranch', f'{__name__}:CollectionBranch')


@dataclass(frozen=True)
class NodeBranch(Branch):
    label: str
    child: GraphNode
    @AIaDataObjectField(dataFieldName='label', order=0)
    def getLabel(self) -> str: return self.label
    @AIaDataObjectField(dataFieldName='node', order=1)
    def getNode(self) -> GraphNode: return self.child


@dataclass(frozen=True)
class ScalarBranch(Branch):
    text: str
    @AIaDataObjectField(dataFieldName='text', order=0)
    def getText(self) -> str: return self.text


def test_choice_same_branch_rebuilds_once_and_merges_cyclic_child():
    locTarget, locSource, locChild, locIncoming = (node(v) for v in ('target','source','old','new'))
    locOldChoice = NodeBranch('old label', locChild)
    locNewChoice = NodeBranch('new label', locIncoming)
    locTarget.setPayload(locOldChoice)
    locChild.setPayload(locOldChoice)
    locChild.setNext(locTarget)
    locSource.setPayload(locNewChoice)
    locIncoming.setPayload(locNewChoice)
    locIncoming.setNext(locSource)
    locTarget.mergeReferencesFrom(locSource)
    locResult = locTarget.getPayload()
    assert locResult is locChild.getPayload()
    assert locResult is not locOldChoice and locResult is not locNewChoice
    assert locResult.label == 'new label' and locResult.child is locChild
    assert locChild.getId() == 'new' and locChild.getNext() is locTarget
    locSource.setPayload(ScalarBranch('changed branch'))
    locTarget.mergeReferencesFrom(locSource)
    assert locTarget.getPayload() is locSource.getPayload()


def test_variant_value_list_merges_object_alternatives_and_back_reference():
    locTarget, locSource = node('target'), node('source')
    locOld, locNew = AIcVariantSmartDataObject(), AIcVariantSmartDataObject()
    # Open variant storage supports variant SDOs (not arbitrary typed objects).
    locOld.setField('value', 'old')
    locNew.setField('value', 'new')
    locOld.setField('back', locOld)
    locNew.setField('back', locNew)
    locOldList = AIiVariantValue.ListValue((AIiVariantValue.ObjectValue(locOld),))
    locNewList = AIiVariantValue.ListValue((AIiVariantValue.ObjectValue(locNew),))
    locTarget.setPayload(locOldList)
    locSource.setPayload(locNewList)
    locTarget.mergeReferencesFrom(locSource, Policy(S.MERGE_BY_INDEX))
    assert locTarget.getPayload() is locOldList
    assert locOld.getRawValue('value') == 'new' and locOld.getRawValue('back') is locOld
    assert locNew.getRawValue('back') is locNew

@dataclass(frozen=True)
class CollectionBranch(Branch):
    items: AIcBoundedList
    unique: AIcBoundedSet
    @AIaDataObjectField(dataFieldName='items', order=0)
    def getItems(self) -> AIcBoundedList: return self.items
    @AIaDataObjectField(dataFieldName='unique', order=1)
    def getUnique(self) -> AIcBoundedSet: return self.unique


def test_choice_managed_list_and_set_share_merged_child():
    locTarget, locSource, locChild, locIncoming = (node(v) for v in ('target','source','old','new'))
    locList = collection(False, False, [locChild, locChild])
    locSet = collection(False, True, [locChild])
    locChoice = CollectionBranch(locList, locSet)
    locTarget.setPayload(locChoice)
    locSource.setPayload(CollectionBranch(collection(False, False, [locIncoming, locIncoming]),
                                         collection(False, True, [locIncoming])))
    locChild.setNext(locTarget)
    locIncoming.setNext(locSource)
    locTarget.mergeReferencesFrom(locSource, Policy(S.MERGE_BY_INDEX))
    assert locTarget.getPayload() is locChoice
    assert locList[0] is locList[1] is next(iter(locSet)) is locChild
    assert locChild.getNext() is locTarget and locChild.getId() == 'new'


def test_set_preflight_considers_all_member_updates_together():
    locTarget, locSource = node('target'), node('source')
    locA, locB = node('A'), node('B')
    locSet = collection(False, True, [locA, locB])
    locTarget.setPayload(locSet)
    locTarget.setNext(locA)
    locTarget.setAlias(locB)
    locSource.setNext(node('C'))
    locSource.setAlias(node('C'))
    from eu.algites.lib.common.object.change.aix_change_rejected_exception import AIxChangeRejectedException
    with pytest.raises(AIxChangeRejectedException, match='duplicate set'):
        locTarget.mergeReferencesFrom(locSource)
    assert locTarget.getId() == 'target'
    assert locA.getId() == 'A' and locB.getId() == 'B'
    locSource.setNext(node('B'))
    locSource.setAlias(node('A'))
    locTarget.mergeReferencesFrom(locSource)
    assert list(locSet)[0] is locA and list(locSet)[1] is locB
    assert locA.getId() == 'B' and locB.getId() == 'A'
