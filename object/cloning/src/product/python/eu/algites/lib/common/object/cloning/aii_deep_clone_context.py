"""Identity-keyed context for one synchronous graph-clone operation."""
from __future__ import annotations
from typing import TYPE_CHECKING
if TYPE_CHECKING:
    from .aii_deep_clone_entry import AIiDeepCloneEntry

class AIiDeepCloneContext:
    def getClonedObjects(self) -> dict[int, 'AIiDeepCloneEntry']:
        """Return an id-keyed memo with strong original references in each value."""
        raise NotImplementedError
