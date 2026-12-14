"""Value and shared-reference topology equality across SDO, proxy and containers."""
from __future__ import annotations

from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import (
    AIaSmartDataObjectImplementationBinding,
)
from eu.algites.lib.data.smartdataobject.impl.common.aic_smart_data_object_proxy import AIcSmartDataObjectProxy
from eu.algites.lib.data.smartdataobject.impl.common.ais_smart_data_object_graph_values import (
    equivalent, graph_hash,
)


class Node(AIiDataObject):
    """Minimal recursive read-only contract."""

    @AIaDataObjectField(dataFieldName='next')
    def getNext(self) -> Node:
        """Return the next node in the graph."""
        ...


@AIaSmartDataObjectImplementationBinding(readContracts=(Node,))
class NodeSDO(AIcTypedSmartDataObject, Node):
    """Mutable graph-node fixture exposing generated-style read access."""
    def __init__(self, aMapping=None):
        super().__init__(aMapping)


    def getNext(self) -> Node:
        """Return the effective next node."""
        return self.get_EffectiveField('Next')

    def setNext(self, target: Node) -> None:
        """Assign the next node, making the raw reference explicit."""
        self.set_RawField('Next', target)


class NodeReadOnlyProxy(AIcSmartDataObjectProxy[NodeSDO], Node):
    """Test-only generated-style proxy with no mutators."""

    def getNext(self) -> Node:
        """Read the next node without creating a mutable reference."""
        return self._getReadOnlyEffectiveField('Next')


def self_cycle() -> NodeSDO:
    """Build a distinct object referencing itself."""
    node = NodeSDO()
    node.setNext(node)
    return node


def test_self_cycle_proxy_equality_and_hash() -> None:
    """Equivalent self-cycles and their read-only views must be interchangeable."""
    first, second = self_cycle(), self_cycle()
    first._sdo_read_only_proxy = NodeReadOnlyProxy(first)
    second._sdo_read_only_proxy = NodeReadOnlyProxy(second)
    assert first == second
    assert hash(first) == hash(second)
    assert first == first.getReadOnlyProxy()
    assert first.getReadOnlyProxy() == second
    assert hash(first.getReadOnlyProxy()) == hash(first)


def test_aliasing_and_cycle_lengths_are_not_conflated() -> None:
    """Object identity topology matters even if every node has equal scalar data."""
    single = self_cycle()
    left, right = NodeSDO(), NodeSDO()
    left.setNext(right)
    right.setNext(left)
    assert single != left
    another = self_cycle()
    original = {'left': single, 'right': single}
    same = {'right': another, 'left': another}
    assert equivalent(original, same)
    assert graph_hash(original) == graph_hash(same)
    same['right'] = self_cycle()
    assert not equivalent(original, same)


def test_cycle_safe_lists_and_distinct_missing_state() -> None:
    """Raw presence, not just getter results, contributes to equality."""
    first, second = [], []
    first.append(first)
    second.append(second)
    assert equivalent(first, second)
    assert graph_hash(first) == graph_hash(second)
    assert NodeSDO() != self_cycle()
