"""Validated candidate list mutation with immutable snapshots of references."""
from eu.algites.lib.common.object.change.aii_change_event import AIiChangeEvent

class AIcdListChangeEvent(AIiChangeEvent):
    def __init__(self, source, old_values, new_values):
        self.source = source
        self.old_values = tuple(old_values)
        self.new_values = tuple(new_values)

    def getSource(self): return self.source
    def getOldValues(self): return self.old_values
    def getNewValues(self): return self.new_values
