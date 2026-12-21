"""Marker base for typed change events."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta

class AIiChangeEvent(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    """Base type without assumptions about an event's contents."""
