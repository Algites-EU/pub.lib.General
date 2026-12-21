"""Clone contracts: raw field identity, mixed cycles, class checks and cleanup."""
from __future__ import annotations
from typing import Self
from eu.algites.lib.common.object.cloning.aii_deep_clone_context import AIiDeepCloneContext

import pytest

from eu.algites.lib.common.object.cloning.aii_deeply_cloneable import AIiDeeplyCloneable
from eu.algites.lib.common.object.cloning.aii_cloneable import AIiCloneable
from eu.algites.lib.common.object.cloning.ais_deep_clone_utils import AIsDeepCloneUtils
from eu.algites.lib.common.list.aic_bounded_list import AIcBoundedList
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject


class Payload(AIiDataObject):
    @AIaDataObjectField(dataFieldName='payload')
    def getPayload(self) -> object: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Payload,))
class Node(AIcTypedSmartDataObject, Payload):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getPayload(self) -> object:
        return self.get_EffectiveField('Payload')

    def setPayload(self, value):
        self.set_RawField('Payload', value)


class Box(AIiDeeplyCloneable['Box']):
    def __init__(self, value=None):
        self.value = value

    def clone(self) -> Box:
        return type(self)(self.value)

    def deepCloneWithContext(self, aContext: AIiDeepCloneContext) -> Box:
        existing = AIsDeepCloneUtils.findClone(self, aContext)
        if existing is not None:
            return existing
        cloned = type(self)()
        AIsDeepCloneUtils.registerClone(self, cloned, aContext)
        cloned.value = AIsDeepCloneUtils.deepCloneValue(self.value, aContext)
        return cloned


def test_shallow_sdo_keeps_raw_references_and_new_proxy():
    original = Node()
    shared = {'value': []}
    original.setPayload(shared)
    original._sdo_read_only_proxy = object()
    clone = original.clone()
    assert type(clone) is Node and clone is not original
    assert clone.getRawValue('Payload') is shared
    assert clone._sdo_values is not original._sdo_values
    assert clone._sdo_collection_views is not original._sdo_collection_views
    assert not hasattr(clone, '_sdo_read_only_proxy')
    assert not Node().clone().isRawFieldPresent('Payload')


def test_mixed_set_list_map_sdo_cycle_and_shared_aliases():
    original = Node()
    leaf = Box()
    outer = {leaf}
    items = [outer, outer]
    leaf.value = [{'back': original, 'container': items}]
    original.setPayload(items)
    cloned = original.deepClone()
    assert type(cloned) is Node and cloned is not original
    copied_items = cloned.getRawValue('Payload')
    assert copied_items is not items and copied_items[0] is copied_items[1]
    copied_leaf = next(iter(copied_items[0]))
    assert copied_leaf is not leaf
    assert copied_leaf.value[0]['back'] is cloned
    assert copied_leaf.value[0]['container'] is copied_items
    assert AIsDeepCloneUtils.getCurrentContext() is None


def test_standard_container_cycle_and_unsupported_values():
    original = Node()
    cycle = []
    cycle.append(cycle)
    unsupported = object()
    original.setPayload([cycle, unsupported])
    result = original.deepClone().getRawValue('Payload')
    assert result[0] is not cycle and result[0][0] is result[0]
    assert result[1] is unsupported


def test_bounded_and_mapped_lists_are_independently_cloned():
    bounded = AIcBoundedList(1, 4)
    bounded.add(bounded)
    shallow = bounded.clone()
    deep = bounded.deepClone()
    assert shallow is not bounded and shallow[0] is bounded
    assert deep is not bounded and deep[0] is deep
    assert (deep.getMinSize(), deep.getMaxSize()) == (1, 4)
    mapping = AIcMultiMappedList()
    mapping.append(Box())
    cloned = mapping.deepClone()
    assert type(cloned) is AIcMultiMappedList and cloned is not mapping
    assert cloned[0] is not mapping[0]


def test_type_mismatch_reports_expected_and_actual_and_cleans_context():
    class Incorrect(Box):
        def deepCloneWithContext(self, aContext: AIiDeepCloneContext) -> Box:
            return Box()

    with pytest.raises(TypeError, match='Expected:.*Incorrect.*actual:.*Box'):
        Incorrect().deepClone()
    assert AIsDeepCloneUtils.getCurrentContext() is None
    assert Box().deepClone().value is None


def test_exception_always_cleans_context():
    class Failure(Box):
        def deepCloneWithContext(self, aContext: AIiDeepCloneContext) -> Box:
            raise RuntimeError('clone crashed')

    with pytest.raises(RuntimeError, match='clone crashed'):
        Failure().deepClone()
    assert AIsDeepCloneUtils.getCurrentContext() is None


def test_identity_map_does_not_consult_equals_hash():
    class Dangerous(Box):
        def __eq__(self, other):
            raise AssertionError('must not compare source objects')

        def __hash__(self):
            raise AssertionError('must not hash source objects')

    original = Dangerous()
    clone = original.deepClone()
    assert clone is not original and type(clone) is Dangerous


def test_tuple_cycle_via_mutable_list_reuses_final_tuple():
    """An immutable tuple can form a cycle through a separately allocated list."""
    container = []
    original_tuple = (container,)
    container.append(original_tuple)
    source = Node()
    source.setPayload(original_tuple)
    result = source.deepClone().getRawValue('Payload')
    assert result is not original_tuple
    assert type(result) is tuple and result[0][0] is result


def test_repeated_shallow_cloneable_leaves_keep_single_clone_identity():
    class Shallow(AIiCloneable['Shallow']):
        def __init__(self, child=None):
            self.child = child

        def clone(self) -> Shallow:
            return Shallow(self.child)

    root = Node()
    shared = Shallow(object())
    root.setPayload([shared, shared])
    first, second = root.deepClone().getRawValue('Payload')
    assert first is second and first is not shared and first.child is shared.child


def test_wrong_sdo_clone_class_reports_expected_and_actual():
    class Wrong(Node):
        def createEmptyClone(self) -> Self:
            return Node()

    with pytest.raises(TypeError, match='Expected:.*Wrong.*actual:.*Node'):
        Wrong().deepClone()
    assert AIsDeepCloneUtils.getCurrentContext() is None


def test_custom_value_handler_recurses_through_standard_containers():
    """An SDO override must reach noncloneable leaves nested inside list/map."""
    class Leaf:
        def __init__(self, back=None):
            self.back = back

    class CustomNode(Node):
        def deepCloneValue(self, aValue, aContext):
            if isinstance(aValue, Leaf):
                existing = AIsDeepCloneUtils.findClone(aValue, aContext)
                if existing is not None:
                    return existing
                clone = Leaf()
                AIsDeepCloneUtils.registerClone(aValue, clone, aContext)
                clone.back = self.deepCloneValue(aValue.back, aContext)
                return clone
            return super().deepCloneValue(aValue, aContext)

    original = CustomNode()
    leaf = Leaf(original)
    original.setPayload({'items': [leaf, leaf]})
    cloned = original.deepClone()
    items = cloned.getRawValue('Payload')['items']
    assert items[0] is items[1]
    assert items[0] is not leaf
    assert items[0].back is cloned


def test_multimapped_list_subclass_clone_preserves_runtime_class():
    """A valid user-derived Python collection retains its exact concrete class."""
    class DerivedMultiMappedList(AIcMultiMappedList):
        pass

    original = DerivedMultiMappedList()
    original.append(Box())
    shallow = original.clone()
    deep = original.deepClone()
    assert type(shallow) is DerivedMultiMappedList
    assert type(deep) is DerivedMultiMappedList
    assert shallow[0] is original[0]
    assert deep[0] is not original[0]
