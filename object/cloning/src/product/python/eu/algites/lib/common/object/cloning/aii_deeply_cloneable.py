"""Graph-aware clone protocol, with operation-scoped context management."""
from __future__ import annotations
from typing import Generic, TypeVar
from .aii_cloneable import AIiCloneable
from .aii_deep_clone_context import AIiDeepCloneContext
T = TypeVar('T')

class AIiDeeplyCloneable(AIiCloneable[T], Generic[T], abstract=True):
    """Deep clone with a shared identity map preserving aliases and cycles."""

    def deepClone(self) -> T:
        """Run the operation with a safely installed and removed context."""
        from .ais_deep_clone_utils import AIsDeepCloneUtils
        return AIsDeepCloneUtils.executeDeepCloningWithContext(self)

    def deepCloneWithContext(self, aContext: 'AIiDeepCloneContext') -> T:
        """Register an allocated clone before recursively cloning children."""
        raise NotImplementedError
