"""Marker for writable SmartDataObjects and generated read-only proxies."""
from eu.algites.lib.data.dataobject.aii_data_object import AIiDataObject
class AIiSdoValueSource(AIiDataObject, abstract=True):
    pass
