"""Identity-preserving deep cloning with exception-safe per-thread context."""
from __future__ import annotations
from threading import local
from collections.abc import Mapping
from .aii_cloneable import AIiCloneable
from .aii_deeply_cloneable import AIiDeeplyCloneable
from .aic_deep_clone_context import AIcDeepCloneContext
from .aic_deep_clone_entry import AIcDeepCloneEntry

class AIsDeepCloneUtils:
    """One strong operation context per thread; nested calls reuse it."""
    _context = local()

    @staticmethod
    def getCurrentContext():
        """Return the currently active context or None."""
        return getattr(AIsDeepCloneUtils._context, 'value', None)

    @staticmethod
    def checkedClone(aOriginal, aCloned):
        """Require exactly the same concrete type, including a descriptive error."""
        if type(aOriginal) is not type(aCloned):
            expected = f'{type(aOriginal).__module__}.{type(aOriginal).__qualname__}'
            actual = ('null' if aCloned is None else
                      f'{type(aCloned).__module__}.{type(aCloned).__qualname__}')
            raise TypeError(f'Cloning returned an object of an unexpected class. Expected: {expected}, actual: {actual}')
        return aCloned

    @staticmethod
    def executeDeepCloningWithContext(aObjectToClone, aContextFactory=None):
        """Run a deep clone; only its outermost invocation removes the context."""
        if not isinstance(aObjectToClone, AIiDeeplyCloneable):
            raise TypeError('Expected AIiDeeplyCloneable')
        context = AIsDeepCloneUtils.getCurrentContext()
        if context is not None:
            return AIsDeepCloneUtils.checkedClone(aObjectToClone,
                                                 aObjectToClone.deepCloneWithContext(context))
        context = aContextFactory() if aContextFactory is not None else None
        if context is None:
            context = AIcDeepCloneContext()
        AIsDeepCloneUtils._context.value = context
        try:
            return AIsDeepCloneUtils.checkedClone(aObjectToClone,
                                                 aObjectToClone.deepCloneWithContext(context))
        finally:
            del AIsDeepCloneUtils._context.value

    @staticmethod
    def findClone(aOriginal, aContext):
        """Return the recorded clone by identity, never by __eq__ or __hash__."""
        entry = aContext.getClonedObjects().get(id(aOriginal))
        if entry is None:
            return None
        if entry.getOriginalObject() is not aOriginal:
            raise RuntimeError('Identity collision in deep clone context')
        return entry.getClonedObject()

    @staticmethod
    def registerClone(aOriginal, aClone, aContext):
        """Record a clone before visiting members, rejecting conflicting pairs."""
        if aOriginal is None or aClone is None:
            raise ValueError('Source and clone cannot be None')
        existing = AIsDeepCloneUtils.findClone(aOriginal, aContext)
        if existing is not None:
            if existing is not aClone:
                raise RuntimeError('Original already has a different clone')
            return
        aContext.getClonedObjects()[id(aOriginal)] = AIcDeepCloneEntry(aOriginal, aClone)

    @staticmethod
    def deepCloneValue(aValue, aContext, aCloneChild=None):
        """Clone supported standard containers, or share unsupported objects."""
        if aCloneChild is None:
            aCloneChild = AIsDeepCloneUtils.deepCloneValue
        if aValue is None:
            return None
        existing = AIsDeepCloneUtils.findClone(aValue, aContext)
        if existing is not None:
            return existing
        if isinstance(aValue, AIiDeeplyCloneable):
            return AIsDeepCloneUtils.checkedClone(aValue, aValue.deepCloneWithContext(aContext))
        if isinstance(aValue, list):
            clone = []
            AIsDeepCloneUtils.registerClone(aValue, clone, aContext)
            clone.extend(aCloneChild(value, aContext) for value in aValue)
            return clone
        if isinstance(aValue, dict):
            clone = {}
            AIsDeepCloneUtils.registerClone(aValue, clone, aContext)
            for key, value in aValue.items():
                clone[aCloneChild(key, aContext)] = aCloneChild(value, aContext)
            return clone
        if isinstance(aValue, set):
            clone = set()
            AIsDeepCloneUtils.registerClone(aValue, clone, aContext)
            for value in aValue:
                clone.add(aCloneChild(value, aContext))
            return clone
        if isinstance(aValue, tuple):
            # Immutable tuples have no partially constructible instance. A tuple
            # participating in a cycle requires a separate deferred-link facility.
            # A tuple may participate in a cycle through a mutable list. A
            # recursive visit can complete this tuple while we are cloning
            # its children, so consult the memo again before allocation.
            items = [aCloneChild(value, aContext) for value in aValue]
            already = AIsDeepCloneUtils.findClone(aValue, aContext)
            if already is not None:
                return already
            clone = tuple(items)
            AIsDeepCloneUtils.registerClone(aValue, clone, aContext)
            return clone
        if isinstance(aValue, AIiCloneable):
            clone = AIsDeepCloneUtils.checkedClone(aValue, aValue.clone())
            AIsDeepCloneUtils.registerClone(aValue, clone, aContext)
            return clone
        return aValue
