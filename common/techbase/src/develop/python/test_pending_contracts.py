"""Late name binding must not pin owners or validate unrelated classes."""
import gc
import weakref
from unittest.mock import patch

from eu.algites.lib.common.techbase.aic_abstract_interface_meta import AIcAbstractInterfaceMeta as Meta
from eu.algites.lib.common.techbase.ais_pending_contracts import AIsPendingContracts as Index


def test_selective_notification_and_lazy_binding():
    class Base(metaclass=Meta, abstract=True):
        def get(self) -> 'LateFirst': ...

    class Another(metaclass=Meta, abstract=True):
        def get(self) -> 'LateOther': ...

    class First(Base):
        def get(self) -> int: return 1

    class Second(Another):
        def get(self) -> str: return 'value'

    with patch.object(Meta, '_collect_checks', wraps=Meta._collect_checks) as calls:
        for _ in range(20):
            First()
            Second()
        assert calls.call_count == 0
        try:
            globals()['LateFirst'] = int
            Meta.notify_contract_name_available(__name__, 'LateFirst')
            assert calls.call_count == 1
            assert First._algites_contract_state == 'VALIDATED'
            assert Second._algites_contract_state == 'PENDING'
            assert First not in Index.waiting
            globals()['LateOther'] = str
            Second()
            assert calls.call_count == 2
            assert Second not in Index.waiting
        finally:
            globals().pop('LateFirst', None)
            globals().pop('LateOther', None)


def test_weak_reverse_index():
    def create():
        class Base(metaclass=Meta, abstract=True):
            def get(self) -> 'NeverBoundHere': ...

        class Child(Base):
            def get(self) -> int: return 0
        assert Child in Index.by_name[__name__, 'NeverBoundHere']
        return weakref.ref(Child), weakref.ref(Base)

    child, base = create()
    gc.collect()
    assert child() is None and base() is None
    assert (__name__, 'NeverBoundHere') not in Index.by_name


def test_retries_only_previously_pending_members():
    from eu.algites.lib.common.techbase.ais_method_signature_utils import AIsMethodSignatureUtils

    class Base(metaclass=Meta, abstract=True):
        def first(self) -> 'PendingMemberOne': ...
        def second(self) -> 'PendingMemberTwo': ...
        def ready(self) -> int: ...

    class Child(Base):
        def first(self) -> int: return 1
        def second(self) -> str: return 'value'
        def ready(self) -> int: return 2

    with patch.object(AIsMethodSignatureUtils, 'validate',
                      wraps=AIsMethodSignatureUtils.validate) as calls:
        try:
            globals()['PendingMemberOne'] = int
            Meta.notify_contract_name_available(__name__, 'PendingMemberOne')
            assert calls.call_count == 2  # both pending members, never ready()
            assert Child._algites_contract_state == 'PENDING'
            assert (__name__, 'PendingMemberOne') not in Index.by_name
            calls.reset_mock()
            globals()['PendingMemberTwo'] = str
            Child()
            assert calls.call_count == 1
            assert Child._algites_contract_state == 'VALIDATED'
            assert Child not in Index.members
        finally:
            globals().pop('PendingMemberOne', None)
            globals().pop('PendingMemberTwo', None)
