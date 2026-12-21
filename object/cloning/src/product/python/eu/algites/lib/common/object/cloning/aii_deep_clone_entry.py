"""Pair holding strong references to an original node and its clone."""
from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta
class AIiDeepCloneEntry(metaclass=AIcAbstractInterfaceMeta, abstract=True):
    def getOriginalObject(self):
        """Return the original object."""
        raise NotImplementedError

    def getClonedObject(self):
        """Return the allocated clone, possibly not yet populated."""
        raise NotImplementedError
