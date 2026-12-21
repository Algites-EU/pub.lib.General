"""Names observed during validation. Never retain classes, frames or namespaces."""
import builtins
from contextvars import ContextVar
import sys
from weakref import WeakKeyDictionary, WeakSet, WeakValueDictionary, ref


class AIsPendingContracts:
    # All index operations run under the metaclass validation lock.
    collecting = ContextVar('algites_missing_contract_names', default=None)
    waiting = WeakKeyDictionary()
    members = WeakKeyDictionary()
    by_name = WeakValueDictionary()

    @classmethod
    def missing(cls, name, namespace, owner):
        capture = cls.collecting.get()
        if capture is None:
            return
        module = namespace.get('__name__')
        scope = sys.modules.get(module)
        if not name or scope is None or vars(scope) is not namespace or owner is None:
            # An exec namespace may change independently of sys.modules.
            capture.add(None)
            return
        capture.add((module, name, ref(owner)))

    @classmethod
    def forget(cls, target):
        cls.members.pop(target, None)
        previous = cls.waiting.pop(target, {})
        for bucket in previous.values():
            bucket.discard(target)

    @classmethod
    def replace(cls, target, missing):
        cls.forget(target)
        if not missing or None in missing:
            return
        dependencies = {}
        for module, name, owner in missing:
            bucket = cls.by_name.setdefault((module, name), WeakSet())
            bucket.add(target)
            dependencies[module, name, owner] = bucket
        cls.waiting[target] = dependencies

    @classmethod
    def changed(cls, target):
        dependencies = cls.waiting.get(target)
        if dependencies is None:
            return True
        for module, name, owner in dependencies:
            scope = sys.modules.get(module)
            declared = owner()
            if (scope is None or declared is None or name in vars(scope)
                    or name in vars(builtins)
                    or any(name in vars(base) for base in declared.__mro__)):
                return True
        return False
