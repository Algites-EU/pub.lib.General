import pytest
from eu.algites.lib.common.set.aic_bounded_set import AIcBoundedSet
from eu.algites.lib.common.set.aic_multi_mapped_set import AIcMultiMappedSet

@pytest.mark.parametrize("factory", [lambda: AIcBoundedSet(1, 2),
                                      lambda: AIcMultiMappedSet(min_size=1, max_size=2)])
def test_order_uniqueness_bounds_and_clone(factory):
    value = factory()
    assert not value.isValid()
    assert value.addAll([2, 1, 2])
    assert list(value) == [2, 1]
    assert value == {1, 2}
    assert not value.add(2)
    with pytest.raises(ValueError):
        value.addAll([3, 4])
    assert list(value) == [2, 1]
    assert value.clone() == value
    assert value.deepClone() == value
    with pytest.raises(TypeError):
        hash(value)

def test_unhashable_elements_and_atomic_edit():
    value = AIcBoundedSet(1, 2)
    value.addAll([[1], [1], [2]])
    value.modifyAtomically(lambda items: (items.clear(), items.add([3])))
    assert list(value) == [[3]]


@pytest.mark.parametrize("factory", [AIcBoundedSet, AIcMultiMappedSet])
def test_strict_replacement_rejects_duplicates_without_mutation(factory):
    value = factory()
    value.addAll([2, 1])
    with pytest.raises(ValueError):
        value.prepareAtomicReplacement([3, 3])
    assert list(value) == [2, 1]


def test_read_only_set_is_live():
    from eu.algites.lib.common.set.aic_read_only_bounded_set import AIcReadOnlyBoundedSet
    source = AIcBoundedSet()
    view = AIcReadOnlyBoundedSet(source)
    source.add(2)
    assert list(view) == [2]
    with pytest.raises(TypeError):
        view.clear()
    assert list(source) == [2]
