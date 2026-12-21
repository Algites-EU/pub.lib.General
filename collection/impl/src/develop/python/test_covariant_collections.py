"""Covariant public collection contracts preserve existing runtime operations."""
from collections.abc import MutableSequence, MutableSet

from eu.algites.lib.common.techbase.ais_type_compatibility_utils import AIsTypeCompatibilityUtils
from eu.algites.lib.common.techbase.collection.aii_mutable_covariant_sequence import AIiMutableCovariantSequence
from eu.algites.lib.common.techbase.collection.aii_mutable_covariant_set import AIiMutableCovariantSet
from eu.algites.lib.common.list.aii_bounded_list import AIiBoundedList
from eu.algites.lib.common.list.aii_multi_mapped_list import AIiMultiMappedList
from eu.algites.lib.common.list.aii_key_definition import AIiKeyDefinition
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from eu.algites.lib.common.list.aic_key_definition import AIcKeyDefinition
from eu.algites.lib.common.list.aic_read_only_multi_mapped_list import AIcReadOnlyMultiMappedList
from eu.algites.lib.common.set.aii_bounded_set import AIiBoundedSet
from eu.algites.lib.common.set.aii_multi_mapped_set import AIiMultiMappedSet
from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet


class Animal:
    pass


class Dog(Animal):
    pass


def test_public_collection_variance():
    subtype = AIsTypeCompatibilityUtils.is_subtype
    for contract in (AIiMutableCovariantSequence, AIiMutableCovariantSet,
                     AIiBoundedList, AIiMultiMappedList, AIiBoundedSet, AIiMultiMappedSet):
        assert subtype(contract[Dog], contract[Animal]) is True
        assert subtype(contract[Animal], contract[Dog]) is False
        assert contract.__parameters__[0].__covariant__
    assert subtype(MutableSequence[Dog], MutableSequence[Animal]) is False
    assert subtype(MutableSet[Dog], MutableSet[Animal]) is False
    for concrete in (AIcBoundedList, AIcMultiMappedList, AIcBoundedSet, AIcMultiMappedSet):
        assert not concrete.__parameters__[0].__covariant__
    assert subtype(AIiKeyDefinition[Animal, str], AIiKeyDefinition[Dog, object]) is True


def test_collection_operations_and_live_subsequence():
    a, b = Dog(), Dog()
    bounded = AIcBoundedList()
    bounded.append(a)
    assert isinstance(bounded, MutableSequence)
    assert list(bounded) == [a]
    key = AIcKeyDefinition('identity', id, True)
    mapped = AIcMultiMappedList([key], [a])
    sub = mapped.sub_list(0, 1)
    assert isinstance(sub, AIiMutableCovariantSequence)
    assert isinstance(sub, MutableSequence)
    sub.append(b)
    assert list(mapped) == [a, b]
    assert mapped.map_by_key_type(key)[id(b)] == (b,)
    ro = AIcReadOnlyMultiMappedList(mapped).sub_list(0, 2)
    assert isinstance(ro, AIiMutableCovariantSequence)
    try:
        ro.clear()
    except TypeError:
        pass
    else:
        raise AssertionError('Read-only sublist accepted a mutation')
    assert list(mapped) == [a, b]
    bounded_set = AIcBoundedSet()
    bounded_set.modifyAtomically(lambda candidate: candidate.add(a))
    assert isinstance(bounded_set, MutableSet)
    assert list(bounded_set) == [a]
    mapped_set = AIcMultiMappedSet([key], [a])
    mapped_set.add(b)
    assert isinstance(mapped_set, MutableSet)
    assert mapped_set.map_by_key_type(key)[id(b)] == (b,)
