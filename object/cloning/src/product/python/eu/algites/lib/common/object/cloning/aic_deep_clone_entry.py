"""Default source/clone entry, including strong source retention."""
from .aii_deep_clone_entry import AIiDeepCloneEntry

class AIcDeepCloneEntry(AIiDeepCloneEntry):
    def __init__(self, aOriginalObject, aClonedObject):
        if aOriginalObject is None or aClonedObject is None:
            raise ValueError('Clone entry requires both source and clone')
        self._original = aOriginalObject
        self._cloned = aClonedObject

    def getOriginalObject(self):
        return self._original

    def getClonedObject(self):
        return self._cloned
