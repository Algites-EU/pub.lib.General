"""Default id-keyed context mirroring Java IdentityHashMap semantics."""
from .aii_deep_clone_context import AIiDeepCloneContext
from .aii_deep_clone_entry import AIiDeepCloneEntry

class AIcDeepCloneContext(AIiDeepCloneContext):
    def __init__(self):
        self._cloned_objects = {}

    def getClonedObjects(self) -> dict[int, AIiDeepCloneEntry]:
        return self._cloned_objects
