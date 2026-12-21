"""Typed SDO change event contract."""
from eu.algites.lib.common.object.change.aii_change_event import AIiChangeEvent

class AIiSdoChangeEvent(AIiChangeEvent, abstract=True):
    """Concrete events expose origin, semantic path and raw before/after state."""
