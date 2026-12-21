"""Marker for data objects allowed as facade or component inputs."""
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject


class AIiInputDataObject(AIiDataObject, abstract=True):
    """Marker for data objects allowed as facade or component inputs."""
    pass
