"""Pair holding strong references to an original node and its clone."""
class AIiDeepCloneEntry:
    def getOriginalObject(self):
        """Return the original object."""
        raise NotImplementedError

    def getClonedObject(self):
        """Return the allocated clone, possibly not yet populated."""
        raise NotImplementedError
