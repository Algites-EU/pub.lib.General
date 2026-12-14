"""Reusable cyclic, multi-parent SDO graph for change, equality and cloning tests."""
from __future__ import annotations

from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import (
    AIaSmartDataObjectImplementationBinding,
)

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aic_sdo_resolved_key_definition import (
    AIcSdoResolvedKeyDefinition,
)
from eu.algites.lib.common.list.aic_multi_mapped_list import AIcMultiMappedList


class GraphNode(AIiDataObject):
    @AIaDataObjectField(dataFieldName='id')
    def getId(self) -> str: ...

    @AIaDataObjectField(dataFieldName='next')
    def getNext(self) -> GraphNode: ...

    @AIaDataObjectField(dataFieldName='alias')
    def getAlias(self) -> GraphNode: ...

    @AIaDataObjectField(dataFieldName='payload')
    def getPayload(self) -> object: ...


@AIaSmartDataObjectImplementationBinding(readContracts=(GraphNode,))
class GraphNodeSDO(AIcTypedSmartDataObject, GraphNode):
    def __init__(self, aMapping=None):
        super().__init__(aMapping)

    def getId(self) -> str: return self.get_EffectiveField('Id')
    def setId(self, value: str) -> None: self.set_RawField('Id', value)
    def getNext(self) -> GraphNode: return self.get_EffectiveField('Next')
    def setNext(self, value: GraphNode) -> None: self.set_RawField('Next', value)
    def getAlias(self) -> GraphNode: return self.get_EffectiveField('Alias')
    def setAlias(self, value: GraphNode) -> None: self.set_RawField('Alias', value)
    def getPayload(self) -> object: return self.get_EffectiveField('Payload')
    def setPayload(self, value: object) -> None: self.set_RawField('Payload', value)


def make_complex_graph(count: int = 7) -> list[GraphNodeSDO]:
    """Two interleaved directed cycles with multiple edges to shared objects."""
    nodes = [GraphNodeSDO() for _ in range(count)]
    for i, node in enumerate(nodes):
        node.setId(f'node-{i}')
    for i, node in enumerate(nodes):
        node.setNext(nodes[(i + 1) % count])
        node.setAlias(nodes[(i + 3) % count])
    return nodes


def make_dual_indexed_list(nodes: list[GraphNodeSDO]) -> AIcMultiMappedList:
    """Indexes direct ID and a nested, mutable alias ID, both uniquely."""
    definitions = (
        AIcSdoResolvedKeyDefinition('ById', ('Id',), True),
        AIcSdoResolvedKeyDefinition('ByAliasId', ('Alias.Id',), True),
    )
    values = AIcMultiMappedList(definitions, dynamic_key_defs=False)
    values.append(nodes[0])
    values.append(nodes[1])
    return values
