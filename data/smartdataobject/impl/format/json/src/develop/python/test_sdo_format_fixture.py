"""Independent graph node fixture for optional format renderer tests."""
from __future__ import annotations
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
from eu.algites.lib.data.dataobject.aia_data_object_field import AIaDataObjectField

from eu.algites.lib.data.smartdataobject.impl.common.aic_typed_smart_data_object import AIcTypedSmartDataObject
from eu.algites.lib.data.smartdataobject.impl.common.aia_smart_data_object_implementation_binding import AIaSmartDataObjectImplementationBinding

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


