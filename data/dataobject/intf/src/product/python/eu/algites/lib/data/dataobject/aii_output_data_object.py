"""Marker for data objects allowed as facade or component outputs."""
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject


class AIiOutputDataObject(AIiDataObject, abstract=True):
    """Marker for data objects allowed as facade or component outputs."""
    pass
